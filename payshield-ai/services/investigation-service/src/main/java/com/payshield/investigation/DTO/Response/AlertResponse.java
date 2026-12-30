package com.payshield.investigation.DTO.Response;

import java.time.Instant;
import java.util.UUID;

import com.payshield.investigation.Enums.RiskCategory;

public record AlertResponse(

        UUID id,

        UUID transactionId,

        UUID riskResultId,

        String customerRef,

        Integer riskScore,

        RiskCategory riskCategory,

        Integer rulesetVersion,

        Instant evaluatedAt,

        String correlationId,

        Instant createdAt

) {
}