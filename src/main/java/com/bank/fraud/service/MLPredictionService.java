package com.bank.fraud.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.client.RestClientException;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class MLPredictionService {

    private final RestTemplate restTemplate;

    @Value("${ml.service.url:http://localhost:5000}")
    private String mlServiceUrl;

    @Value("${ml.service.enabled:false}")
    private boolean mlServiceEnabled;

    @Value("${ml.service.fallback.enabled:true}")
    private boolean mlServiceFallbackEnabled;

    public MLPredictionResponse predictFraud(double amount, List<Double> features) {
        if (!mlServiceEnabled) {
            log.debug("ML service is disabled, using fallback scorer");
            return fallbackPrediction("ML service disabled", amount, features);
        }

        try {
            String url = mlServiceUrl + "/predict";
            
            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("amount", amount);
            requestBody.put("features", features);

            long startTime = System.currentTimeMillis();
            
            MLPredictionResponse response = restTemplate.postForObject(
                    url,
                    requestBody,
                    MLPredictionResponse.class
            );

            if (response == null) {
                return fallbackPrediction("ML service returned null response", amount, features);
            }

            long duration = System.currentTimeMillis() - startTime;
            log.info("ML prediction completed in {}ms, fraud_probability: {}", 
                     duration, response.getFraudProbability());

            if (duration > 100) {
                log.warn("ML prediction took {}ms, exceeds 100ms threshold", duration);
            }

            return response;

        } catch (RestClientException e) {
            log.warn("ML service unavailable or error: {}, using fallback scorer", e.getMessage());
            return fallbackPrediction(e.getMessage(), amount, features);
        } catch (Exception e) {
            log.error("Unexpected error calling ML service", e);
            return fallbackPrediction(e.getMessage(), amount, features);
        }
    }

    private MLPredictionResponse fallbackPrediction(String reason, double amount, List<Double> features) {
        if (!mlServiceFallbackEnabled) {
            return MLPredictionResponse.builder()
                    .fraudProbability(0.0)
                    .fraudLabel(0)
                    .error(reason)
                    .build();
        }

        double hour = featureAt(features, 3);
        double weekendFlag = featureAt(features, 7);
        double locationRisk = featureAt(features, 8);
        double unknownReceiver = featureAt(features, 13);

        double score = 0.02;
        score += Math.min(0.20, Math.log1p(Math.max(0.0, amount)) / 30.0);

        if (amount >= 10000) {
            score += 0.50;
        } else if (amount >= 5000) {
            score += 0.25;
        }

        if (hour <= 4 || hour >= 23) {
            score += 0.08;
        }
        if (weekendFlag > 0.5) {
            score += 0.04;
        }
        if (locationRisk > 0.5) {
            score += 0.30;
        }
        if (unknownReceiver > 0.5) {
            score += 0.12;
        }

        double fraudProbability = Math.max(0.01, Math.min(0.99, score));
        int fraudLabel = fraudProbability >= 0.70 ? 1 : 0;

        return MLPredictionResponse.builder()
                .fraudProbability(fraudProbability)
                .fraudLabel(fraudLabel)
                .error("FALLBACK_ML: " + reason)
                .build();
    }

    private double featureAt(List<Double> features, int index) {
        if (features == null || index < 0 || index >= features.size() || features.get(index) == null) {
            return 0.0;
        }
        return features.get(index);
    }

    public boolean isServiceHealthy() {
        if (!mlServiceEnabled) {
            return false;
        }

        try {
            String url = mlServiceUrl + "/health";
            String response = restTemplate.getForObject(url, String.class);
            return response != null;
        } catch (Exception e) {
            log.warn("ML service health check failed: {}", e.getMessage());
            return false;
        }
    }
}
