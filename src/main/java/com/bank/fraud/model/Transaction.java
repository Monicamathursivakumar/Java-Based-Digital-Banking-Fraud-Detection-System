package com.bank.fraud.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Entity
@Table(name = "transactions")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Transaction {

    @Id
    @Column(name = "transaction_id")
    private String transactionId;

    @Column(name = "account_number")
    private String accountNumber;

    @Column(name = "sender")
    private String sender;

    @Column(name = "receiver")
    private String receiver;

    @Column(name = "amount")
    private double amount;

    @Column(name = "timestamp")
    private LocalDateTime timestamp;

    @Column(name = "location")
    private String location;

    @Column(name = "device_id")
    private String deviceId;

    @Column(name = "transaction_type")
    private String transactionType; // UPI, CARD, NETBANKING

    @Column(name = "status")
    private String status; // APPROVED, DECLINED

    @Column(name = "fraud_flag")
    private boolean fraudFlag;

    @Column(name = "ml_probability")
    private Double mlProbability;

    @Column(name = "ml_prediction")
    private Integer mlPrediction;

    @Column(name = "detection_method")
    private String detectionMethod;

    @Transient
    private List<Double> modelFeatures;

    @Transient
    private Boolean sourceFraudLabel;
}
