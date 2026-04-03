package com.bank.fraud.service;

import com.bank.fraud.model.HistoricalTransaction;
import com.bank.fraud.model.Transaction;
import com.bank.fraud.repository.HistoricalTransactionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class SimulationEngineService {

    private final FraudDetectionService fraudDetectionService;
    private final DataLoaderService dataLoaderService;
    private final HistoricalTransactionRepository historicalTransactionRepository;
    private final Random random = new Random();
    private volatile boolean datasetLoadAttempted = false;

    @Value("${fraud.simulation.enabled:true}")
    private boolean isSimulationEnabled;

    @Value("${fraud.simulation.high-risk-rate:10}")
    private int highRiskRate;

    @Value("${fraud.simulation.medium-risk-rate:18}")
    private int mediumRiskRate;

        private final List<String> accounts = Arrays.asList(
            "ACCT-1001", "ACCT-1002", "ACCT-1003", "ACCT-1004", "ACCT-1005", "ACCT-1006",
            "ACCT-2001", "ACCT-2002", "ACCT-2003", "ACCT-3001", "ACCT-3002", "ACCT-4001"
        );
        private final List<String> safeLocations = Arrays.asList("New York, US", "London, UK", "Tokyo, JP", "Paris, FR", "Toronto, CA", "Sydney, AU");
        private final List<String> riskLocations = Arrays.asList("Lagos, NG", "Moscow, RU", "Shenzhen, CN");
        private final List<String> safeMerchants = Arrays.asList("Amazon", "Starbucks", "Walmart", "Apple", "Target", "BestBuy");
        private final List<String> riskMerchants = Arrays.asList("Unknown Vendor", "Unverified Merchant", "Offshore Transfer");
    private final List<String> types = Arrays.asList("CARD", "NETBANKING", "UPI");

    @Scheduled(fixedRateString = "${fraud.simulation.rate:5000}")
    public void generateMockTransaction() {
        if (!isSimulationEnabled) {
            return;
        }

        ensureHistoricalDatasetLoaded();

        HistoricalTransaction historicalTransaction = sampleHistoricalTransaction();
        if (historicalTransaction != null) {
            Transaction datasetTransaction = buildTransactionFromHistorical(historicalTransaction);
            log.info("Simulating CSV-backed transaction: {}", datasetTransaction.getTransactionId());
            fraudDetectionService.evaluateTransaction(datasetTransaction);
            return;
        }

        int trafficRoll = random.nextInt(100);
        boolean isHighRisk = trafficRoll < highRiskRate;
        boolean isMediumRisk = !isHighRisk && trafficRoll < highRiskRate + mediumRiskRate;

        String account = accounts.get(random.nextInt(accounts.size()));
        String location = safeLocations.get(random.nextInt(safeLocations.size()));
        String merchant = safeMerchants.get(random.nextInt(safeMerchants.size()));
        double amount = 15 + (1400 * random.nextDouble());

        if (isHighRisk) {
            amount = 7000 + (32000 * random.nextDouble());
            location = riskLocations.get(random.nextInt(riskLocations.size()));
            merchant = riskMerchants.get(random.nextInt(riskMerchants.size()));
        } else if (isMediumRisk) {
            amount = 900 + (4500 * random.nextDouble());
            if (random.nextBoolean()) {
                location = riskLocations.get(random.nextInt(riskLocations.size()));
            }
            if (random.nextBoolean()) {
                merchant = riskMerchants.get(random.nextInt(riskMerchants.size()));
            }
        }

        Transaction mockTransaction = Transaction.builder()
                .transactionId("SIM-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase())
                .accountNumber(account)
                .sender("User " + account)
                .receiver(merchant)
                .amount(Math.round(amount * 100.0) / 100.0)
                .timestamp(LocalDateTime.now())
                .location(location)
                .deviceId("DEV-" + random.nextInt(9000))
                .transactionType(types.get(random.nextInt(types.size())))
                .fraudFlag(false)
                .status("PENDING")
                .build();

        log.info("Simulating new transaction: {}", mockTransaction.getTransactionId());
        fraudDetectionService.evaluateTransaction(mockTransaction);
    }

    private void ensureHistoricalDatasetLoaded() {
        if (historicalTransactionRepository.count() > 0 || datasetLoadAttempted) {
            return;
        }

        datasetLoadAttempted = true;

        try {
            Path datasetPath = Path.of(System.getProperty("user.dir"), "creditcard.csv");
            if (Files.exists(datasetPath)) {
                long loaded = dataLoaderService.loadCreditCardDataset(datasetPath.toString());
                log.info("Loaded {} records from creditcard.csv for simulation", loaded);
            } else {
                log.warn("creditcard.csv not found at {}, simulation will use fallback synthetic generation", datasetPath);
            }
        } catch (Exception e) {
            log.warn("Unable to load creditcard.csv for simulation: {}", e.getMessage());
        }
    }

    private HistoricalTransaction sampleHistoricalTransaction() {
        long total = historicalTransactionRepository.count();
        if (total == 0) {
            return null;
        }

        boolean sampleFraud = random.nextInt(100) < highRiskRate;
        long classCount = historicalTransactionRepository.countByFraudLabel(sampleFraud);
        if (classCount == 0) {
            sampleFraud = false;
            classCount = historicalTransactionRepository.countByFraudLabel(false);
        }
        if (classCount == 0) {
            return historicalTransactionRepository.findAll(PageRequest.of((int) (random.nextLong(total)), 1))
                    .stream()
                    .findFirst()
                    .orElse(null);
        }

        int index = (int) (random.nextLong(classCount));
        return historicalTransactionRepository.findByFraudLabel(sampleFraud, PageRequest.of(index, 1))
                .stream()
                .findFirst()
                .orElse(null);
    }

    private Transaction buildTransactionFromHistorical(HistoricalTransaction historical) {
        boolean fraudLabel = historical.isFraudLabel();
        String account = accounts.get(random.nextInt(accounts.size()));
        String location = fraudLabel
                ? riskLocations.get(random.nextInt(riskLocations.size()))
                : safeLocations.get(random.nextInt(safeLocations.size()));
        String merchant = fraudLabel
                ? riskMerchants.get(random.nextInt(riskMerchants.size()))
                : safeMerchants.get(random.nextInt(safeMerchants.size()));

        LocalDateTime timestamp = LocalDateTime.now()
                .withHour(Math.floorMod(historical.getTime() / 3600, 24))
                .withMinute(Math.floorMod(historical.getTime() / 60, 60))
                .withSecond(Math.floorMod(historical.getTime(), 60));

        return Transaction.builder()
                .transactionId("SIM-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase())
                .accountNumber(account)
                .sender("CSV User " + account)
                .receiver(merchant)
                .amount(Math.round(historical.getAmount() * 100.0) / 100.0)
                .timestamp(timestamp)
                .location(location)
                .deviceId("DEV-" + random.nextInt(9000))
                .transactionType(types.get(random.nextInt(types.size())))
                .fraudFlag(false)
                .status("PENDING")
                .modelFeatures(List.of(
                        valueOrZero(historical.getV1()), valueOrZero(historical.getV2()), valueOrZero(historical.getV3()), valueOrZero(historical.getV4()),
                        valueOrZero(historical.getV5()), valueOrZero(historical.getV6()), valueOrZero(historical.getV7()), valueOrZero(historical.getV8()),
                        valueOrZero(historical.getV9()), valueOrZero(historical.getV10()), valueOrZero(historical.getV11()), valueOrZero(historical.getV12()),
                        valueOrZero(historical.getV13()), valueOrZero(historical.getV14()), valueOrZero(historical.getV15()), valueOrZero(historical.getV16()),
                        valueOrZero(historical.getV17()), valueOrZero(historical.getV18()), valueOrZero(historical.getV19()), valueOrZero(historical.getV20()),
                        valueOrZero(historical.getV21()), valueOrZero(historical.getV22()), valueOrZero(historical.getV23()), valueOrZero(historical.getV24()),
                        valueOrZero(historical.getV25()), valueOrZero(historical.getV26()), valueOrZero(historical.getV27()), valueOrZero(historical.getV28())
                ))
                .sourceFraudLabel(fraudLabel)
                .build();
    }

    private double valueOrZero(Double value) {
        return value == null ? 0.0 : value;
    }

    public void setSimulationEnabled(boolean enabled) {
        this.isSimulationEnabled = enabled;
        log.info("Simulation engine enabled: {}", enabled);
    }

    public boolean isSimulationEnabled() {
        return isSimulationEnabled;
    }
}
