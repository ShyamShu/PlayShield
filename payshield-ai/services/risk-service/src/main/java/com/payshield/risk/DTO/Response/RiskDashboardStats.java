package com.payshield.risk.DTO.Response;



public interface RiskDashboardStats {

    Long getTotalTransactions();

    Long getHighRiskTransactions();

    Long getMediumRiskTransactions();

    Long getLowRiskTransactions();

    Double getAverageRiskScore();
}

