package com.payshield.risk.Repository;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.payshield.risk.DTO.Response.RiskDashboardStats;
import com.payshield.risk.Entity.RiskResult;

public interface RiskResultRepository
        extends JpaRepository<RiskResult, UUID>, JpaSpecificationExecutor<RiskResult> {

    Optional<RiskResult> findByTransactionId(UUID transactionId);

    Optional<RiskResult> findBySourceEventId(UUID sourceEventId);

    @Query("""
    SELECT
        COUNT(r) AS totalTransactions,

        SUM(CASE WHEN r.category =
            com.payshield.risk.Enums.RiskCategory.HIGH
            THEN 1L ELSE 0L END) AS highRiskTransactions,

        SUM(CASE WHEN r.category =
            com.payshield.risk.Enums.RiskCategory.MEDIUM
            THEN 1L ELSE 0L END) AS mediumRiskTransactions,

        SUM(CASE WHEN r.category =
            com.payshield.risk.Enums.RiskCategory.LOW
            THEN 1L ELSE 0L END) AS lowRiskTransactions,

        AVG(r.score) AS averageRiskScore

    FROM RiskResult r
    """)
    RiskDashboardStats getDashboardStats();

    @Query("""
    SELECT
        COUNT(r) AS totalTransactions,

        SUM(CASE WHEN r.category =
            com.payshield.risk.Enums.RiskCategory.HIGH
            THEN 1L ELSE 0L END) AS highRiskTransactions,

        SUM(CASE WHEN r.category =
            com.payshield.risk.Enums.RiskCategory.MEDIUM
            THEN 1L ELSE 0L END) AS mediumRiskTransactions,

        SUM(CASE WHEN r.category =
            com.payshield.risk.Enums.RiskCategory.LOW
            THEN 1L ELSE 0L END) AS lowRiskTransactions,

        AVG(r.score) AS averageRiskScore

    FROM RiskResult r

    WHERE r.evaluatedAt >= :from
      AND r.evaluatedAt <= :to
    """)
    RiskDashboardStats getDashboardStatsByDateRange(
            @Param("from") Instant from,
            @Param("to") Instant to
    );

}
