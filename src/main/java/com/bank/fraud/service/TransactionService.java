package com.bank.fraud.service;

import com.bank.fraud.model.Transaction;
import com.bank.fraud.repository.TransactionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class TransactionService {

    private final TransactionRepository transactionRepository;

    public void saveTransaction(Transaction transaction) {
        transactionRepository.save(transaction);
        log.info("Transaction saved: {}", transaction.getTransactionId());
    }

    public List<Transaction> getAllTransactions() {
        return transactionRepository.findAll();
    }

    public long getTotalTransactionCount() {
        return transactionRepository.count();
    }

    public Transaction getTransactionById(String id) {
        return transactionRepository.findById(id).orElse(null);
    }

    public int countRecentTransactions(String accountNumber, java.time.LocalDateTime start, java.time.LocalDateTime end) {
        return transactionRepository.countByAccountNumberAndTimestampBetween(accountNumber, start, end);
    }
}
