package com.payshield.risk.DTO.Response;



import java.time.Instant;
import java.util.UUID;

import com.payshield.risk.Enums.RiskCategory;

public record RiskResultSummaryResponse(
        UUID transactionId,
        String customerRef,
        Integer riskScore,
        RiskCategory riskCategory,
        Integer rulesetVersion,
        Instant evaluatedAt
) {}

