package com.bank.fraud.repository;

import com.bank.fraud.model.Alert;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AlertRepository extends JpaRepository<Alert, Long> {

    List<Alert> findByTransactionId(String transactionId);

    List<Alert> findAllByOrderByCreatedAtDesc();
}
