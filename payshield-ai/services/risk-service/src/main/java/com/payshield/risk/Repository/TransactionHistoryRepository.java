package com.payshield.risk.Repository;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.payshield.risk.Entity.TransactionHistory;

public interface TransactionHistoryRepository extends JpaRepository<TransactionHistory, UUID> {
    
}
