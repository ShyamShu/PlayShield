package com.payshield.risk.Repository;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.payshield.risk.Entity.TransactionHistory;

public interface TransactionHistoryRepository
        extends JpaRepository<TransactionHistory, UUID> {

    // Count transactions made by a customer within a time window.
    @Query("""
        SELECT COUNT(t)
        FROM TransactionHistory t
        WHERE t.customerRef = :customerRef
          AND t.occurredAt >= :startTime
          AND t.occurredAt <= :endTime
        """)
    long countCustomerTransactions(
            @Param("customerRef") String customerRef,
            @Param("startTime") Instant startTime,
            @Param("endTime") Instant endTime
    );

    // Count transactions with the same amount within a time window.
    @Query("""
        SELECT COUNT(t)
        FROM TransactionHistory t
        WHERE t.customerRef = :customerRef
          AND t.amount = :amount
          AND t.currency = :currency
          AND t.occurredAt >= :startTime
          AND t.occurredAt <= :endTime
        """)
    long countIdenticalAmountTransactions(
            @Param("customerRef") String customerRef,
            @Param("amount") BigDecimal amount,
            @Param("currency") String currency,
            @Param("startTime") Instant startTime,
            @Param("endTime") Instant endTime
    );

    // Calculate average transaction amount over a historical period.
    @Query("""
        SELECT AVG(t.amount)
        FROM TransactionHistory t
        WHERE t.customerRef = :customerRef
          AND t.currency = :currency
          AND t.occurredAt >= :startTime
          AND t.occurredAt < :endTime
        """)
    BigDecimal calculateAverageTransactionAmount(
            @Param("customerRef") String customerRef,
            @Param("currency") String currency,
            @Param("startTime") Instant startTime,
            @Param("endTime") Instant endTime
    );

    // Count failed transactions within a time window.
    @Query("""
    SELECT COUNT(t)
    FROM TransactionHistory t
    WHERE t.customerRef = :customerRef
      AND t.paymentStatus IN (
          com.payshield.risk.Enums.PaymentStatus.FAILED,
          com.payshield.risk.Enums.PaymentStatus.DECLINED
      )
      AND t.occurredAt >= :startTime
      AND t.occurredAt <= :endTime
    """)
    long countFailedTransactions(
            @Param("customerRef") String customerRef,
            @Param("startTime") Instant startTime,
            @Param("endTime") Instant endTime
    );

}
