package com.bank.fraud.repository;

import com.bank.fraud.model.HistoricalTransaction;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface HistoricalTransactionRepository extends JpaRepository<HistoricalTransaction, Long> {
    long countByFraudLabel(boolean fraudLabel);

    List<HistoricalTransaction> findByFraudLabel(boolean fraudLabel, Pageable pageable);
}
