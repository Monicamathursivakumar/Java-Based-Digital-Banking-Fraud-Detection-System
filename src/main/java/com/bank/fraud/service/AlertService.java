package com.bank.fraud.service;

import com.bank.fraud.model.Alert;
import com.bank.fraud.model.Transaction;
import com.bank.fraud.repository.AlertRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class AlertService {

    private final AlertRepository alertRepository;

    public void createAlert(Transaction transaction, String ruleTriggered, int riskScore, String message) {
        Alert alert = Alert.builder()
                .transactionId(transaction.getTransactionId())
                .ruleTriggered(ruleTriggered)
                .riskScore(riskScore)
                .message(message)
                .createdAt(LocalDateTime.now())
                .mlConfidence(0.0)
                .detectionSource("RULE_BASED")
                .build();

        log.warn("🚨 FRAUD ALERT DETECTED: {} | TXN: {} | SCORE: {}", ruleTriggered, transaction.getTransactionId(), riskScore);
        alertRepository.save(alert);
    }

    public void createAlert(Transaction transaction, String ruleTriggered, int riskScore, String message, 
                           double mlConfidence, String detectionSource) {
        Alert alert = Alert.builder()
                .transactionId(transaction.getTransactionId())
                .ruleTriggered(ruleTriggered)
                .riskScore(riskScore)
                .message(message)
                .createdAt(LocalDateTime.now())
                .mlConfidence(mlConfidence)
                .detectionSource(detectionSource)
                .build();

        log.warn("🚨 FRAUD ALERT DETECTED: {} | TXN: {} | SCORE: {} | ML_CONF: {}", 
                 ruleTriggered, transaction.getTransactionId(), riskScore, String.format("%.2f", mlConfidence));
        alertRepository.save(alert);
    }

    public List<Alert> getAllAlerts() {
        return alertRepository.findAllByOrderByCreatedAtDesc();
    }

    public List<Alert> getAlertsByTransactionId(String transactionId) {
        return alertRepository.findByTransactionId(transactionId);
    }
    
    public long getTotalAlertCount() {
        return alertRepository.count();
    }
}
