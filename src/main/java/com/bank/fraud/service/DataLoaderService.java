package com.bank.fraud.service;

import com.bank.fraud.model.HistoricalTransaction;
import com.bank.fraud.repository.HistoricalTransactionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class DataLoaderService {

    private final HistoricalTransactionRepository historicalTransactionRepository;

    public long loadCreditCardDataset(String csvFilePath) {
        log.info("Loading Credit Card Fraud Detection dataset from: {}", csvFilePath);
        
        File file = new File(csvFilePath);
        if (!file.exists()) {
            log.error("CSV file not found at: {}", csvFilePath);
            throw new RuntimeException("CSV file not found: " + csvFilePath);
        }

        List<HistoricalTransaction> transactions = new ArrayList<>();
        long recordsLoaded = 0;

        try (BufferedReader br = new BufferedReader(new FileReader(file))) {
            String line;
            br.readLine(); // Skip header
            
            int lineNumber = 1;
            while ((line = br.readLine()) != null) {
                lineNumber++;
                try {
                    String[] values = line.split(",");
                    
                    if (values.length < 31) {
                        log.warn("Skipping line {}: insufficient columns", lineNumber);
                        continue;
                    }

                    HistoricalTransaction transaction = HistoricalTransaction.builder()
                            .time(Integer.parseInt(values[0]))
                            .v1(parseDouble(values[1]))
                            .v2(parseDouble(values[2]))
                            .v3(parseDouble(values[3]))
                            .v4(parseDouble(values[4]))
                            .v5(parseDouble(values[5]))
                            .v6(parseDouble(values[6]))
                            .v7(parseDouble(values[7]))
                            .v8(parseDouble(values[8]))
                            .v9(parseDouble(values[9]))
                            .v10(parseDouble(values[10]))
                            .v11(parseDouble(values[11]))
                            .v12(parseDouble(values[12]))
                            .v13(parseDouble(values[13]))
                            .v14(parseDouble(values[14]))
                            .v15(parseDouble(values[15]))
                            .v16(parseDouble(values[16]))
                            .v17(parseDouble(values[17]))
                            .v18(parseDouble(values[18]))
                            .v19(parseDouble(values[19]))
                            .v20(parseDouble(values[20]))
                            .v21(parseDouble(values[21]))
                            .v22(parseDouble(values[22]))
                            .v23(parseDouble(values[23]))
                            .v24(parseDouble(values[24]))
                            .v25(parseDouble(values[25]))
                            .v26(parseDouble(values[26]))
                            .v27(parseDouble(values[27]))
                            .v28(parseDouble(values[28]))
                            .amount(parseDouble(values[29]))
                            .fraudLabel("1".equals(values[30].trim()))
                            .createdAt(LocalDateTime.now())
                            .build();

                    transactions.add(transaction);
                    recordsLoaded++;

                    if (transactions.size() >= 1000) {
                        historicalTransactionRepository.saveAll(transactions);
                        log.info("Batch saved: {} records", transactions.size());
                        transactions.clear();
                    }

                } catch (Exception e) {
                    log.warn("Error parsing line {}: {}", lineNumber, e.getMessage());
                }
            }

            if (!transactions.isEmpty()) {
                historicalTransactionRepository.saveAll(transactions);
                log.info("Final batch saved: {} records", transactions.size());
            }

        } catch (Exception e) {
            log.error("Error loading CSV file", e);
            throw new RuntimeException("Failed to load CSV: " + e.getMessage(), e);
        }

        long fraudCount = historicalTransactionRepository.countByFraudLabel(true);
        long normalCount = recordsLoaded - fraudCount;
        
        log.info("Dataset loaded successfully. Total: {}, Fraud: {}, Normal: {}", 
                 recordsLoaded, fraudCount, normalCount);

        return recordsLoaded;
    }

    private Double parseDouble(String value) {
        try {
            return value == null || value.trim().isEmpty() ? 0.0 : Double.parseDouble(value.trim());
        } catch (NumberFormatException e) {
            log.warn("Could not parse double value: {}", value);
            return 0.0;
        }
    }

    /**
     * Get total number of records in the historical transactions table
     */
    public long getTotalRecords() {
        return historicalTransactionRepository.count();
    }

    /**
     * Get number of fraud records in the historical transactions table
     */
    public long getFraudRecords() {
        return historicalTransactionRepository.countByFraudLabel(true);
    }

    /**
     * Clear all records from the historical transactions table
     * WARNING: This is irreversible
     */
    public long clearAllRecords() {
        long count = getTotalRecords();
        historicalTransactionRepository.deleteAll();
        log.warn("All {} records from historical_transactions have been deleted", count);
        return count;
    }
}
