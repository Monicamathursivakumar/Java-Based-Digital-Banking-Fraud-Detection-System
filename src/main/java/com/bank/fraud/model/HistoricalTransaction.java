package com.bank.fraud.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "historical_transactions")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class HistoricalTransaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @Column(name = "time")
    private int time;

    @Column(name = "amount")
    private double amount;

    @Column(name = "fraud_label")
    private boolean fraudLabel;

    @Column(name = "v1")
    private Double v1;
    @Column(name = "v2")
    private Double v2;
    @Column(name = "v3")
    private Double v3;
    @Column(name = "v4")
    private Double v4;
    @Column(name = "v5")
    private Double v5;
    @Column(name = "v6")
    private Double v6;
    @Column(name = "v7")
    private Double v7;
    @Column(name = "v8")
    private Double v8;
    @Column(name = "v9")
    private Double v9;
    @Column(name = "v10")
    private Double v10;
    @Column(name = "v11")
    private Double v11;
    @Column(name = "v12")
    private Double v12;
    @Column(name = "v13")
    private Double v13;
    @Column(name = "v14")
    private Double v14;
    @Column(name = "v15")
    private Double v15;
    @Column(name = "v16")
    private Double v16;
    @Column(name = "v17")
    private Double v17;
    @Column(name = "v18")
    private Double v18;
    @Column(name = "v19")
    private Double v19;
    @Column(name = "v20")
    private Double v20;
    @Column(name = "v21")
    private Double v21;
    @Column(name = "v22")
    private Double v22;
    @Column(name = "v23")
    private Double v23;
    @Column(name = "v24")
    private Double v24;
    @Column(name = "v25")
    private Double v25;
    @Column(name = "v26")
    private Double v26;
    @Column(name = "v27")
    private Double v27;
    @Column(name = "v28")
    private Double v28;

    @Column(name = "created_at")
    private LocalDateTime createdAt;
}
