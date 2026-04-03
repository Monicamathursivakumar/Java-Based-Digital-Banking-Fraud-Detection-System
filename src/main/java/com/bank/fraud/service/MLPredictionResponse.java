package com.bank.fraud.service;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MLPredictionResponse {
    private double fraudProbability;
    private int fraudLabel;
    private String error;
}
