package com.bank.fraud.service;

import com.bank.fraud.model.Transaction;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;


@Service
@RequiredArgsConstructor
@Slf4j
public class FraudDetectionService {

    private final AlertService alertService;
    private final TransactionService transactionService;
    private final MLPredictionService mlPredictionService;
    private final EmailAlertService emailAlertService;

    @Value("${fraud.detection.mode:hybrid}")
    private String detectionMode; // RULE_BASED, ML_BASED, HYBRID

    @Value("${fraud.ml.threshold:0.7}")
    private double mlFraudThreshold;

    @Value("${fraud.rules.high-frequency.limit:3}")
    private int highFrequencyLimit;

    @Value("${fraud.rules.high-frequency.window-minutes:2}")
    private long highFrequencyWindowMinutes;

    @Value("${fraud.rules.unusual-location-codes:NG,RU,CN}")
    private String unusualLocationCodes;

    @Value("${fraud.alert.email-risk-threshold:80}")
    private int emailRiskThreshold;

    public void evaluateTransaction(Transaction transaction) {
        String mode = detectionMode == null ? "HYBRID" : detectionMode.trim().toUpperCase(Locale.ROOT);
        log.info("Evaluating transaction {} for potential fraud (mode: {})", 
                 transaction.getTransactionId(), mode);
        
        boolean isFraudulent = false;
        int riskScore = 0;
        String ruleTriggered = "";
        String message = "";
        String detectionMethod = "HYBRID".equals(mode) ? "HYBRID" : mode;
        double mlProbability = 0.0;

        // ===== RULE-BASED DETECTION =====
        if (!"ML_BASED".equals(mode)) {
            RuleBasedResult ruleResult = evaluateRules(transaction);
            isFraudulent = ruleResult.isFraudulent;
            riskScore = ruleResult.riskScore;
            ruleTriggered = ruleResult.ruleTriggered;
            message = ruleResult.message;
        }

        // ===== ML-BASED DETECTION =====
        if (!"RULE_BASED".equals(mode)) {
            try {
                MLPredictionResponse mlResult = callMLPredictionService(transaction);
                mlProbability = mlResult.getFraudProbability();

                if ("HYBRID".equals(mode)) {
                    // Combine both approaches: if either flags it, mark as fraud
                    if (mlProbability > mlFraudThreshold) {
                        boolean ruleAlreadyFlagged = isFraudulent;
                        isFraudulent = true;
                        detectionMethod = ruleAlreadyFlagged ? "HYBRID(RULE+ML)" : "HYBRID(ML)";
                        if (riskScore < 85) {
                            riskScore = 85;
                        }
                        String mlMessage = "ML fraud probability: " + String.format("%.2f", mlProbability);
                        message = message.isEmpty() ? mlMessage : message + " | " + mlMessage;
                        ruleTriggered = ruleTriggered.isEmpty() ? "ML_HIGH_RISK" : ruleTriggered + ", ML_HIGH_RISK";
                    } else if (isFraudulent) {
                        detectionMethod = "HYBRID(RULE)";
                    }
                } else {
                    // Pure ML mode
                    isFraudulent = mlProbability > mlFraudThreshold;
                    detectionMethod = "ML_BASED";
                    riskScore = (int) (mlProbability * 100);
                    ruleTriggered = "ML_PREDICTION";
                    message = "ML fraud probability: " + String.format("%.2f", mlProbability);
                }
            } catch (Exception e) {
                log.warn("ML prediction failed, falling back to rule-based: {}", e.getMessage());
                detectionMethod = "RULE_BASED(ML_ERROR)";
            }
        }

        // ===== FINALIZE TRANSACTION =====
        if (isFraudulent) {
            transaction.setFraudFlag(true);
            transaction.setStatus("DECLINED");
            transaction.setMlProbability(mlProbability);
            transaction.setMlPrediction(mlProbability > mlFraudThreshold ? 1 : 0);
            transaction.setDetectionMethod(detectionMethod);

            alertService.createAlert(transaction, ruleTriggered, riskScore, message, mlProbability, detectionMethod);
            if (riskScore >= emailRiskThreshold) {
                boolean sent = emailAlertService.sendHighRiskAlert(transaction, riskScore);
                if (!sent) {
                    log.error("High-risk email notification failed for transaction {}", transaction.getTransactionId());
                }
            }
            log.warn("🚨 FRAUD ALERT: {} | SCORE: {} | ML_PROB: {}",
                     ruleTriggered, riskScore, String.format("%.2f", mlProbability));
        } else {
            transaction.setFraudFlag(false);
            transaction.setStatus("APPROVED");
            transaction.setMlProbability(mlProbability);
            transaction.setMlPrediction(0);
            transaction.setDetectionMethod(detectionMethod);
            log.info("✓ Transaction approved | ML_PROB: {}", String.format("%.2f", mlProbability));
        }

        transactionService.saveTransaction(transaction);
    }

    private RuleBasedResult evaluateRules(Transaction transaction) {
        RuleBasedResult result = new RuleBasedResult();

        Set<String> unusualCodes = parseLocationCodes(unusualLocationCodes);
        List<String> reasons = new ArrayList<>();

        // Rule 1: If amount > 20000 -> add high risk
        if (transaction.getAmount() > 20000) {
            result.riskScore += 55;
            reasons.add("Amount above $20,000");
            result.addRule("HIGH_AMOUNT");
        }

        // Rule 2: If location is unusual -> add risk
        String location = transaction.getLocation() == null ? "" : transaction.getLocation().toUpperCase(Locale.ROOT);
        boolean unusualLocation = unusualCodes.stream().anyMatch(location::contains);
        if (unusualLocation) {
            result.riskScore += 20;
            reasons.add("Unusual location detected: " + transaction.getLocation());
            result.addRule("UNUSUAL_LOCATION");
        }

        // Rule 3: If multiple transactions occur quickly -> add risk
        java.time.LocalDateTime endTime = transaction.getTimestamp() == null ? java.time.LocalDateTime.now() : transaction.getTimestamp();
        java.time.LocalDateTime startTime = endTime.minusMinutes(highFrequencyWindowMinutes);
        int recentTxnCount = transactionService.countRecentTransactions(
                transaction.getAccountNumber(), startTime, endTime);

        if (recentTxnCount >= highFrequencyLimit) {
            result.riskScore += 30;
            reasons.add("Multiple quick transactions: " + recentTxnCount + " in " + highFrequencyWindowMinutes + " minutes");
            result.addRule("HIGH_FREQUENCY");
        }

        result.riskScore = Math.min(result.riskScore, 100);
        result.isFraudulent = result.riskScore > emailRiskThreshold;
        result.message = reasons.isEmpty() ? "No risk rule triggered" : String.join(" | ", reasons);

        return result;
    }

    private MLPredictionResponse callMLPredictionService(Transaction transaction) {
        // Convert transaction fields to feature vector for ML prediction
        List<Double> features = generateFeatureVector(transaction);
        return mlPredictionService.predictFraud(transaction.getAmount(), features);
    }

    private List<Double> generateFeatureVector(Transaction transaction) {
        if (transaction.getModelFeatures() != null && transaction.getModelFeatures().size() == 28) {
            return transaction.getModelFeatures();
        }

        // Build exactly 28 engineered features (V1-V28 shape) for ML service compatibility.
        java.time.LocalDateTime ts = transaction.getTimestamp();
        int hour = ts == null ? 12 : ts.getHour();
        int dayOfWeek = ts == null ? 1 : ts.getDayOfWeek().getValue();
        double amount = transaction.getAmount();
        String location = transaction.getLocation() == null ? "" : transaction.getLocation().toUpperCase(Locale.ROOT);
        String txType = transaction.getTransactionType() == null ? "" : transaction.getTransactionType().toUpperCase(Locale.ROOT);
        String receiver = transaction.getReceiver() == null ? "" : transaction.getReceiver().toUpperCase(Locale.ROOT);
        boolean highRiskLocation = location.contains("NG") || location.contains("RU");

        List<Double> features = new ArrayList<>(28);
        features.add(Math.log1p(Math.max(0.0, amount)));                    // V1
        features.add(amount >= 10000 ? 1.0 : 0.0);                          // V2
        features.add(amount >= 5000 ? 1.0 : 0.0);                           // V3
        features.add((double) hour);                                         // V4
        features.add(Math.sin((2 * Math.PI * hour) / 24.0));                // V5
        features.add(Math.cos((2 * Math.PI * hour) / 24.0));                // V6
        features.add((double) dayOfWeek);                                    // V7
        features.add((dayOfWeek == 6 || dayOfWeek == 7) ? 1.0 : 0.0);       // V8
        features.add(highRiskLocation ? 1.0 : 0.0);                          // V9
        features.add(location.isBlank() ? 1.0 : 0.0);                        // V10
        features.add("CARD".equals(txType) ? 1.0 : 0.0);                    // V11
        features.add("NETBANKING".equals(txType) ? 1.0 : 0.0);              // V12
        features.add("UPI".equals(txType) ? 1.0 : 0.0);                     // V13
        features.add(receiver.contains("UNKNOWN") ? 1.0 : 0.0);             // V14
        features.add((hour <= 4 || hour >= 23) ? 1.0 : 0.0);                 // V15
        features.add(transaction.getDeviceId() == null ? 1.0 : 0.0);         // V16

        while (features.size() < 28) {
            features.add(0.0);
        }

        return features;
    }

    private Set<String> parseLocationCodes(String csvCodes) {
        Set<String> parsed = new HashSet<>();
        if (csvCodes == null || csvCodes.isBlank()) {
            return parsed;
        }

        for (String raw : csvCodes.split(",")) {
            String code = raw == null ? "" : raw.trim().toUpperCase(Locale.ROOT);
            if (!code.isBlank()) {
                parsed.add(code);
            }
        }
        return parsed;
    }

    private static class RuleBasedResult {
        boolean isFraudulent = false;
        int riskScore = 0;
        String ruleTriggered = "";
        String message = "";

        void addRule(String rule) {
            if (ruleTriggered == null || ruleTriggered.isBlank()) {
                ruleTriggered = rule;
                return;
            }
            ruleTriggered = ruleTriggered + ", " + rule;
        }
    }
}
