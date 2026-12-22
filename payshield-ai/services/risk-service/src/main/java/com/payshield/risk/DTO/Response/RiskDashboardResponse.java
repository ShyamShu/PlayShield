package com.payshield.risk.DTO.Response;



public record RiskDashboardResponse(

        Long totalTransactions,

        Long highRiskTransactions,

        Long mediumRiskTransactions,

        Long lowRiskTransactions,

        Double averageRiskScore,

        Double highRiskPercentage

) {}

