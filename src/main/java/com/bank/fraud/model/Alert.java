package com.bank.fraud.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "alerts")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Alert {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "alert_id")
    private Long alertId;

    @Column(name = "transaction_id")
    private String transactionId;

    @Column(name = "rule_triggered")
    private String ruleTriggered;

    @Column(name = "risk_score")
    private int riskScore;

    @Column(name = "message", columnDefinition = "TEXT")
    private String message;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "ml_confidence")
    private Double mlConfidence;

    @Column(name = "detection_source")
    private String detectionSource;
}
