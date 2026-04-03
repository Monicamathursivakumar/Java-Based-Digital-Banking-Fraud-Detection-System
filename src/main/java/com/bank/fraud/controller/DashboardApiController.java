package com.bank.fraud.controller;

import com.bank.fraud.model.Alert;
import com.bank.fraud.model.Transaction;
import com.bank.fraud.service.AlertService;
import com.bank.fraud.service.TransactionService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/dashboard")
@RequiredArgsConstructor
public class DashboardApiController {

    private final TransactionService transactionService;
    private final AlertService alertService;

        @GetMapping("/ml-insights")
        public MlInsightsResponse mlInsights() {
        List<Transaction> transactions = transactionService.getAllTransactions();
        List<Alert> alerts = alertService.getAllAlerts();

        long total = transactions.size();
        long fraudActual = transactions.stream().filter(this::isFraudTransaction).count();
        long mlFraudPredictions = transactions.stream()
            .filter(t -> t.getMlPrediction() != null && t.getMlPrediction() == 1)
            .count();

        long tp = transactions.stream()
            .filter(t -> t.getMlPrediction() != null && t.getMlPrediction() == 1 && isFraudTransaction(t))
            .count();
        long fp = transactions.stream()
            .filter(t -> t.getMlPrediction() != null && t.getMlPrediction() == 1 && !isFraudTransaction(t))
            .count();
        long tn = transactions.stream()
            .filter(t -> (t.getMlPrediction() == null || t.getMlPrediction() == 0) && !isFraudTransaction(t))
            .count();
        long fn = transactions.stream()
            .filter(t -> (t.getMlPrediction() == null || t.getMlPrediction() == 0) && isFraudTransaction(t))
            .count();

        double accuracy = total == 0 ? 0.0 : ((tp + tn) * 100.0) / total;
        double precision = (tp + fp) == 0 ? 0.0 : (tp * 100.0) / (tp + fp);
        double recall = (tp + fn) == 0 ? 0.0 : (tp * 100.0) / (tp + fn);
        double avgMlScore = transactions.stream()
            .map(Transaction::getMlProbability)
            .filter(java.util.Objects::nonNull)
            .mapToDouble(v -> v * 100.0)
            .average()
            .orElse(0.0);

        List<ModelSignalPoint> topRiskTransactions = transactions.stream()
            .filter(t -> t.getMlProbability() != null)
            .sorted(Comparator.comparing(Transaction::getMlProbability).reversed())
            .limit(8)
            .map(t -> new ModelSignalPoint(
                t.getTransactionId(),
                t.getAccountNumber(),
                t.getMlProbability() * 100.0,
                isFraudTransaction(t),
                t.getDetectionMethod() == null ? "RULE_BASED" : t.getDetectionMethod()
            ))
            .toList();

        long ruleBasedFlags = alerts.stream()
            .filter(a -> a.getDetectionSource() == null || a.getDetectionSource().toUpperCase(Locale.ROOT).contains("RULE"))
            .count();
        long mlBasedFlags = alerts.stream()
            .filter(a -> a.getDetectionSource() != null && a.getDetectionSource().toUpperCase(Locale.ROOT).contains("ML"))
            .count();

        return new MlInsightsResponse(
            total,
            fraudActual,
            mlFraudPredictions,
            accuracy,
            precision,
            recall,
            avgMlScore,
            ruleBasedFlags,
            mlBasedFlags,
            topRiskTransactions,
            new ConfusionMatrix(tp, fp, tn, fn)
        );
        }

    @GetMapping("/overview")
    public DashboardOverviewResponse overview() {
        List<Transaction> transactions = transactionService.getAllTransactions();
        List<Alert> alerts = alertService.getAllAlerts();

        long totalTransactions = transactions.size();
        long totalFraud = transactions.stream().filter(this::isFraudTransaction).count();
        double fraudRate = totalTransactions == 0 ? 0.0 : (totalFraud * 100.0) / totalTransactions;

        String systemRisk = fraudRate >= 15 ? "CRITICAL"
                : fraudRate >= 8 ? "HIGH"
                : fraudRate >= 4 ? "MEDIUM"
                : "LOW";

        TimeSeriesData timeSeries = build24hTimeSeries(transactions);
        List<RuleDistributionItem> ruleDistribution = buildRuleDistribution(alerts);
        List<RegionRiskItem> regionHeatmap = buildRegionHeatmap(transactions);
        List<LiveTransactionRow> liveTransactions = buildLiveTransactions(transactions);
        List<AlertRow> alertRows = buildAlertRows(alerts);

        List<String> insights = new ArrayList<>();
        insights.add(String.format(Locale.US, "Fraud rate at %.1f%% across %d monitored transactions.", fraudRate, totalTransactions));
        insights.add(buildRegionInsight(regionHeatmap));
        insights.add(buildTopRuleInsight(ruleDistribution));
        insights.add(String.format(Locale.US, "Average risk score for flagged transactions: %d%%.",
                (int) Math.round(liveTransactions.stream()
                        .filter(t -> "DECLINED".equalsIgnoreCase(t.status()))
                        .mapToInt(LiveTransactionRow::riskPercent)
                        .average()
                        .orElse(0.0))));

        return new DashboardOverviewResponse(
                totalTransactions,
                totalFraud,
                fraudRate,
                systemRisk,
                timeSeries,
                ruleDistribution,
                regionHeatmap,
                liveTransactions,
                alertRows,
                insights
        );
    }

        @GetMapping("/transaction/{id}")
        public ResponseEntity<TransactionDetailResponse> transactionDetails(@PathVariable("id") String transactionId) {
        Transaction transaction = transactionService.getTransactionById(transactionId);
        if (transaction == null) {
            return ResponseEntity.notFound().build();
        }

        Alert latestAlert = alertService.getAlertsByTransactionId(transactionId).stream()
            .max(Comparator.comparing(Alert::getCreatedAt, Comparator.nullsLast(Comparator.naturalOrder())))
            .orElse(null);

        int riskScore = latestAlert != null ? latestAlert.getRiskScore() : calculateRiskPercent(transaction);
        String status = transaction.isFraudFlag() ? "BLOCKED" : "APPROVED";
        String triggeredRule = latestAlert != null && latestAlert.getRuleTriggered() != null && !latestAlert.getRuleTriggered().isBlank()
            ? latestAlert.getRuleTriggered()
            : "NONE";
        double mlFraudProbability = transaction.getMlProbability() == null
            ? 0.0
            : Math.max(0.0, Math.min(100.0, transaction.getMlProbability() * 100.0));
        String detectionSource = latestAlert != null && latestAlert.getDetectionSource() != null
            ? latestAlert.getDetectionSource()
            : (transaction.getDetectionMethod() == null ? "RULE_BASED" : transaction.getDetectionMethod());
        String sourceType = inferSourceType(transaction.getTransactionId());

        TransactionDetailResponse payload = new TransactionDetailResponse(
            transaction.getTransactionId(),
            transaction.getAccountNumber(),
            transaction.getAmount(),
            transaction.getLocation() == null ? "UN" : transaction.getLocation(),
            status,
            riskScore,
            triggeredRule,
            mlFraudProbability,
            detectionSource,
            transaction.getTimestamp() == null ? "-" : transaction.getTimestamp().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")),
            sourceType
        );

        return ResponseEntity.ok(payload);
        }

    private TimeSeriesData build24hTimeSeries(List<Transaction> transactions) {
        LocalDateTime anchor = transactions.stream()
            .map(Transaction::getTimestamp)
            .filter(java.util.Objects::nonNull)
            .max(LocalDateTime::compareTo)
            .orElse(LocalDateTime.now())
            .withMinute(0)
            .withSecond(0)
            .withNano(0);
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("HH:mm");

        List<String> labels = new ArrayList<>();
        List<Integer> normalCounts = new ArrayList<>();
        List<Integer> fraudCounts = new ArrayList<>();

        for (int i = 23; i >= 0; i--) {
            LocalDateTime slotStart = anchor.minusHours(i);
            LocalDateTime slotEnd = slotStart.plusHours(1);

            int normal = (int) transactions.stream()
                    .filter(t -> t.getTimestamp() != null
                            && !t.getTimestamp().isBefore(slotStart)
                            && t.getTimestamp().isBefore(slotEnd)
                        && !isFraudTransaction(t))
                    .count();

            int fraud = (int) transactions.stream()
                    .filter(t -> t.getTimestamp() != null
                            && !t.getTimestamp().isBefore(slotStart)
                            && t.getTimestamp().isBefore(slotEnd)
                        && isFraudTransaction(t))
                    .count();

            labels.add(slotStart.format(formatter));
            normalCounts.add(normal);
            fraudCounts.add(fraud);
        }

        return new TimeSeriesData(labels, normalCounts, fraudCounts);
    }

    private List<RuleDistributionItem> buildRuleDistribution(List<Alert> alerts) {
        Map<String, Long> grouped = alerts.stream()
                .flatMap(a -> splitRules(a.getRuleTriggered()).stream())
                .collect(Collectors.groupingBy(s -> s, LinkedHashMap::new, Collectors.counting()));

        long total = Math.max(1L, grouped.values().stream().mapToLong(Long::longValue).sum());
        List<RuleDistributionItem> items = new ArrayList<>();

        grouped.forEach((rule, count) -> {
            int pct = (int) Math.round((count * 100.0) / total);
            items.add(new RuleDistributionItem(rule, pct, count));
        });

        if (items.isEmpty()) {
            items.add(new RuleDistributionItem("NO_ALERTS", 0, 0));
        }

        return items;
    }

    private List<String> splitRules(String ruleTriggered) {
        if (ruleTriggered == null || ruleTriggered.isBlank()) {
            return List.of("UNKNOWN");
        }
        return List.of(ruleTriggered.split(","))
                .stream()
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList();
    }

    private List<RegionRiskItem> buildRegionHeatmap(List<Transaction> transactions) {
        Map<String, List<Transaction>> byRegion = transactions.stream()
                .collect(Collectors.groupingBy(t -> normalizeRegion(t.getLocation())));

        return byRegion.entrySet().stream()
                .map(e -> {
                    long fraudCount = e.getValue().stream().filter(this::isFraudTransaction).count();
                    long totalCount = e.getValue().size();
                    int riskScore = totalCount == 0 ? 0 : (int) Math.round((fraudCount * 100.0) / totalCount);
                    String riskLevel = riskScore >= 30 ? "HIGH" : riskScore >= 15 ? "MEDIUM" : "LOW";
                    return new RegionRiskItem(e.getKey(), riskLevel, riskScore, (int) fraudCount);
                })
                .sorted(Comparator.comparingInt(RegionRiskItem::riskScore).reversed())
                .limit(12)
                .toList();
    }

    private String normalizeRegion(String location) {
        if (location == null || location.isBlank()) {
            return "UN";
        }
        String[] tokens = location.split(",");
        return tokens[tokens.length - 1].trim().toUpperCase(Locale.ROOT);
    }

    private List<LiveTransactionRow> buildLiveTransactions(List<Transaction> transactions) {
        DateTimeFormatter timeFormat = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

        return transactions.stream()
                .sorted(Comparator.comparing(Transaction::getTimestamp, Comparator.nullsLast(Comparator.naturalOrder())).reversed())
            .limit(50)
                .map(t -> {
                    int risk = calculateRiskPercent(t);
                String status = t.isFraudFlag() ? "BLOCKED" : "APPROVED";
                    return new LiveTransactionRow(
                            t.getTimestamp() == null ? "--:--:--" : t.getTimestamp().format(timeFormat),
                            t.getTransactionId(),
                            t.getAccountNumber(),
                    t.getTransactionType(),
                            t.getAmount(),
                    (t.getLocation() == null || t.getLocation().isBlank()) ? "UN" : t.getLocation(),
                            risk,
                            status
                    );
                })
                .toList();
    }

    private int calculateRiskPercent(Transaction t) {
        if (isFraudTransaction(t)) {
            if (t.getMlProbability() != null) {
                return Math.max(70, (int) Math.round(t.getMlProbability() * 100));
            }
            return 85;
        }
        if (t.getMlProbability() != null) {
            return Math.max(1, Math.min(60, (int) Math.round(t.getMlProbability() * 100)));
        }
        return 2;
    }

    private boolean isFraudTransaction(Transaction transaction) {
        if (transaction == null) {
            return false;
        }
        if (transaction.isFraudFlag()) {
            return true;
        }
        return "DECLINED".equalsIgnoreCase(transaction.getStatus());
    }

    private List<AlertRow> buildAlertRows(List<Alert> alerts) {
        return alerts.stream()
                .sorted(Comparator.comparing(Alert::getCreatedAt, Comparator.nullsLast(Comparator.naturalOrder())).reversed())
                .limit(12)
                .map(a -> new AlertRow(
                        a.getTransactionId(),
                        a.getRuleTriggered(),
                        a.getMessage(),
                        a.getRiskScore(),
                        a.getDetectionSource() == null ? "RULE_BASED" : a.getDetectionSource(),
                        a.getCreatedAt() == null ? "-" : a.getCreatedAt().format(DateTimeFormatter.ofPattern("HH:mm:ss"))
                ))
                .toList();
    }

    private String buildRegionInsight(List<RegionRiskItem> heatmap) {
        if (heatmap.isEmpty()) {
            return "No regional risk hotspots detected yet.";
        }
        RegionRiskItem top = heatmap.get(0);
        return String.format(Locale.US, "Most suspicious region: %s (%d incidents)", top.region(), top.fraudCount());
    }

    private String buildTopRuleInsight(List<RuleDistributionItem> distribution) {
        if (distribution.isEmpty()) {
            return "No fraud rule has been triggered yet.";
        }
        RuleDistributionItem top = distribution.stream()
                .max(Comparator.comparingLong(RuleDistributionItem::count))
                .orElse(distribution.get(0));
        return "Top fraud rule triggered: " + top.rule();
    }

    private String inferSourceType(String transactionId) {
        if (transactionId == null || transactionId.isBlank()) {
            return "Unknown Input";
        }
        if (transactionId.startsWith("SIM-")) {
            return "Simulation Engine";
        }
        if (transactionId.startsWith("UI-")) {
            return "Manual Dashboard Trigger";
        }
        return "Dataset / API Input";
    }

    public record DashboardOverviewResponse(
            long totalTransactions,
            long totalFraud,
            double fraudRate,
            String systemRisk,
            TimeSeriesData timeSeries,
            List<RuleDistributionItem> ruleDistribution,
            List<RegionRiskItem> regionHeatmap,
            List<LiveTransactionRow> liveTransactions,
            List<AlertRow> alerts,
            List<String> insights
    ) {}

    public record TimeSeriesData(
            List<String> labels,
            List<Integer> normal,
            List<Integer> fraud
    ) {}

    public record RuleDistributionItem(
            String rule,
            int percent,
            long count
    ) {}

    public record RegionRiskItem(
            String region,
            String riskLevel,
            int riskScore,
            int fraudCount
    ) {}

    public record LiveTransactionRow(
            String time,
            String id,
            String account,
            String type,
            double amount,
            String location,
            int riskPercent,
            String status
    ) {}

    public record AlertRow(
            String transactionId,
            String rule,
            String message,
            int riskScore,
            String source,
            String time
    ) {}

        public record MlInsightsResponse(
            long totalTransactions,
            long actualFraudCount,
            long mlPredictedFraudCount,
            double accuracy,
            double precision,
            double recall,
            double avgMlScore,
            long ruleBasedFlags,
            long mlBasedFlags,
            List<ModelSignalPoint> topRiskTransactions,
            ConfusionMatrix confusionMatrix
        ) {}

        public record ModelSignalPoint(
            String transactionId,
            String accountNumber,
            double mlProbability,
            boolean fraud,
            String detectionMethod
        ) {}

        public record ConfusionMatrix(
            long truePositive,
            long falsePositive,
            long trueNegative,
            long falseNegative
        ) {}

        public record TransactionDetailResponse(
            String transactionId,
            String accountNumber,
            double amount,
            String location,
            String status,
            int riskScore,
            String triggeredRule,
            double mlFraudProbability,
            String detectionSource,
                String timestamp,
                String sourceType
        ) {}
}
