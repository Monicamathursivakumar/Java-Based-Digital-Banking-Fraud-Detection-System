package com.bank.fraud.controller;

import com.bank.fraud.service.DataLoaderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

/**
 * API Controller for loading and managing fraud detection datasets
 * Supports uploading CSV files and importing them into the historical_transactions table
 */
@Slf4j
@RestController
@RequestMapping("/api/dataset")
@RequiredArgsConstructor
public class DataLoaderController {

    private final DataLoaderService dataLoaderService;

    /**
     * Load credit card dataset from uploaded CSV file
     * 
     * @param file Credit card CSV file (columns: V1-V28, Amount, Class)
     * @return LoadResponse with record count and fraud/normal distribution
     */
    @PostMapping("/upload")
    public ResponseEntity<?> uploadDataset(@RequestParam("file") MultipartFile file) {
        log.info("Dataset upload request - File: {}, Size: {} bytes", 
                 file.getOriginalFilename(), file.getSize());
        
        try {
            if (file.isEmpty()) {
                return ResponseEntity.badRequest()
                    .body(Map.of("error", "File is empty"));
            }

            // Validate file type
            String filename = file.getOriginalFilename();
            if (filename == null || !filename.endsWith(".csv")) {
                return ResponseEntity.badRequest()
                    .body(Map.of("error", "Only CSV files are supported"));
            }

            // Save to temp location and load
            String tempPath = System.getProperty("java.io.tmpdir") + "/" + filename;
            file.transferTo(new java.io.File(tempPath));

            long totalRecords = dataLoaderService.loadCreditCardDataset(tempPath);
            
            // Clean up temp file
            new java.io.File(tempPath).delete();

            // Get fraud/normal counts
            long fraudCount = dataLoaderService.getFraudRecords();
            long normalCount = totalRecords - fraudCount;
            
            LoadResponse response = new LoadResponse(totalRecords, fraudCount, normalCount);

            log.info("Dataset loaded successfully - Total: {}, Fraud: {}, Normal: {}", 
                     response.total, response.fraudCount, response.normalCount);

            return ResponseEntity.ok(response);

        } catch (IOException e) {
            log.error("Error processing file upload", e);
            return ResponseEntity.badRequest()
                .body(Map.of("error", "Failed to process file: " + e.getMessage()));
        } catch (Exception e) {
            log.error("Error loading dataset", e);
            return ResponseEntity.status(500)
                .body(Map.of("error", "Failed to load dataset: " + e.getMessage()));
        }
    }

    /**
     * Load dataset from file path on the server
     * 
     * @param filePath Path to CSV file
     * @return LoadResponse with statistics
     */
    @PostMapping("/load")
    public ResponseEntity<?> loadDataset(@RequestParam String filePath) {
        log.info("Dataset load request - Path: {}", filePath);
        
        try {
            java.io.File file = new java.io.File(filePath);
            if (!file.exists()) {
                return ResponseEntity.badRequest()
                    .body(Map.of("error", "File not found: " + filePath));
            }

            if (!filePath.endsWith(".csv")) {
                return ResponseEntity.badRequest()
                    .body(Map.of("error", "Only CSV files are supported"));
            }

            long totalRecords = dataLoaderService.loadCreditCardDataset(filePath);
            
            // Get fraud/normal counts
            long fraudCount = dataLoaderService.getFraudRecords();
            long normalCount = totalRecords - fraudCount;
            
            LoadResponse response = new LoadResponse(totalRecords, fraudCount, normalCount);
            
            log.info("Dataset loaded - Total: {}, Fraud: {}, Normal: {}", 
                     response.total, response.fraudCount, response.normalCount);

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("Error loading dataset from path: {}", filePath, e);
            return ResponseEntity.status(500)
                .body(Map.of("error", "Failed to load dataset: " + e.getMessage()));
        }
    }

    /**
     * Get dataset statistics and status
     * 
     * @return Statistics including record count, fraud rate, last import time
     */
    @GetMapping("/stats")
    public ResponseEntity<?> getDatasetStats() {
        try {
            long totalRecords = dataLoaderService.getTotalRecords();
            long fraudRecords = dataLoaderService.getFraudRecords();
            long normalRecords = totalRecords - fraudRecords;
            double fraudRate = totalRecords > 0 ? (double) fraudRecords / totalRecords * 100 : 0;

            Map<String, Object> stats = new HashMap<>();
            stats.put("totalRecords", totalRecords);
            stats.put("fraudRecords", fraudRecords);
            stats.put("normalRecords", normalRecords);
            stats.put("fraudRate", String.format("%.2f%%", fraudRate));
            stats.put("loaded", totalRecords > 0);

            return ResponseEntity.ok(stats);

        } catch (Exception e) {
            log.error("Error retrieving dataset stats", e);
            return ResponseEntity.status(500)
                .body(Map.of("error", "Failed to retrieve statistics: " + e.getMessage()));
        }
    }

    /**
     * Clear all historical transaction records
     * WARNING: This is irreversible
     * 
     * @return Confirmation of deletion
     */
    @DeleteMapping("/clear")
    public ResponseEntity<?> clearDataset() {
        try {
            log.warn("Dataset clear requested");
            long deletedCount = dataLoaderService.clearAllRecords();
            
            Map<String, Object> response = new HashMap<>();
            response.put("message", "Dataset cleared successfully");
            response.put("deletedRecords", deletedCount);

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("Error clearing dataset", e);
            return ResponseEntity.status(500)
                .body(Map.of("error", "Failed to clear dataset: " + e.getMessage()));
        }
    }

    /**
     * Response DTO for dataset load operations
     */
    public static class LoadResponse {
        public long total;
        public long fraudCount;
        public long normalCount;
        public double fraudRate;
        public String message;

        public LoadResponse(long total, long fraudCount, long normalCount) {
            this.total = total;
            this.fraudCount = fraudCount;
            this.normalCount = normalCount;
            this.fraudRate = total > 0 ? (double) fraudCount / total * 100 : 0;
            this.message = String.format(
                "Successfully loaded %d records (%d fraud, %d normal, %.2f%% fraud rate)",
                total, fraudCount, normalCount, fraudRate
            );
        }
    }
}
