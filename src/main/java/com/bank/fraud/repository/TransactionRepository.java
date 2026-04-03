package com.bank.fraud.repository;

import com.bank.fraud.model.Transaction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface TransactionRepository extends JpaRepository<Transaction, String> {

    List<Transaction> findByAccountNumberAndTimestampBetween(String accountNumber, LocalDateTime start, LocalDateTime end);

    int countByAccountNumberAndTimestampBetween(String accountNumber, LocalDateTime start, LocalDateTime end);
}
