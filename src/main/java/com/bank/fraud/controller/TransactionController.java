package com.bank.fraud.controller;

import com.bank.fraud.model.Transaction;
import com.bank.fraud.service.TransactionService;
import com.bank.fraud.service.FraudDetectionService;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Controller
@RequiredArgsConstructor
public class TransactionController {

    private final TransactionService transactionService;
    private final FraudDetectionService fraudDetectionService;

    @GetMapping("/transactions")
    public String viewTransactions(Model model) {
        model.addAttribute("transactions", buildManualAndSimulationFeed(300));
        return "transactions";
    }

    @PostMapping("/api/transactions")
    @ResponseBody
    public ResponseEntity<String> addTransaction(@RequestBody Transaction transaction, HttpSession session) {
        if (isAnalyst(session)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("Analyst role is view-only.");
        }
        fraudDetectionService.evaluateTransaction(transaction);
        return ResponseEntity.ok("Transaction Processed: " + transaction.getTransactionId());
    }

    @GetMapping("/api/transactions")
    @ResponseBody
    public List<Transaction> getTransactions() {
        return buildManualAndSimulationFeed(300);
    }

    private List<Transaction> buildManualAndSimulationFeed(int limit) {
        Comparator<Transaction> byNewest = Comparator.comparing(
                Transaction::getTimestamp,
                Comparator.nullsLast(Comparator.reverseOrder())
        );

        return transactionService.getAllTransactions().stream()
                .filter(this::isManualOrSimulation)
                .sorted(byNewest)
                .limit(limit)
                .toList();
    }

    private boolean isManualOrSimulation(Transaction transaction) {
        if (transaction == null || transaction.getTransactionId() == null) {
            return false;
        }

        return transaction.getTransactionId().startsWith("UI-")
                || transaction.getTransactionId().startsWith("SIM-");
    }

    @PostMapping("/transactions/manual")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> addManualTransaction(@RequestBody Transaction transaction, HttpSession session) {
        Map<String, Object> response = new LinkedHashMap<>();

        if (isAnalyst(session)) {
            response.put("ok", false);
            response.put("message", "Analyst role is view-only.");
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(response);
        }

        if (transaction == null) {
            response.put("ok", false);
            response.put("message", "Request body is required.");
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
        }

        if (transaction.getAccountNumber() == null || transaction.getAccountNumber().isBlank()) {
            response.put("ok", false);
            response.put("message", "Account number is required.");
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
        }

        if (transaction.getAmount() <= 0) {
            response.put("ok", false);
            response.put("message", "Amount must be greater than 0.");
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
        }

        if (transaction.getTransactionId() == null || transaction.getTransactionId().isBlank()) {
            transaction.setTransactionId("UI-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        }

        if (transaction.getTimestamp() == null) {
            transaction.setTimestamp(LocalDateTime.now());
        }

        if (transaction.getTransactionType() == null || transaction.getTransactionType().isBlank()) {
            transaction.setTransactionType("CARD");
        }

        if (transaction.getSender() == null || transaction.getSender().isBlank()) {
            transaction.setSender("Manual Analyst");
        }

        if (transaction.getReceiver() == null || transaction.getReceiver().isBlank()) {
            transaction.setReceiver("Manual Destination");
        }

        if (transaction.getDeviceId() == null || transaction.getDeviceId().isBlank()) {
            transaction.setDeviceId("MANUAL-ENTRY");
        }

        if (transaction.getLocation() == null || transaction.getLocation().isBlank()) {
            transaction.setLocation("Unknown, UN");
        }

        transaction.setStatus("PENDING");
        transaction.setFraudFlag(false);

        fraudDetectionService.evaluateTransaction(transaction);

        response.put("ok", true);
        response.put("transactionId", transaction.getTransactionId());
        response.put("status", transaction.getStatus());
        response.put("fraudFlag", transaction.isFraudFlag());
        response.put("message", "Manual transaction evaluated successfully.");
        return ResponseEntity.ok(response);
    }

    private boolean isAnalyst(HttpSession session) {
        String role = (String) session.getAttribute("authRole");
        return role != null && "Analyst".equalsIgnoreCase(role.trim());
    }
}
