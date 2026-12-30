package com.payshield.investigation.DTO.Response;

import java.time.Instant;
import java.util.UUID;

import com.payshield.investigation.Enums.RiskCategory;

import tools.jackson.databind.JsonNode;

public record AlertEvidenceResponse(

        UUID id,

        UUID transactionId,

        UUID riskResultId,

        UUID sourceEventId,

        String customerRef,

        Integer riskScore,

        RiskCategory riskCategory,

        Integer rulesetVersion,

        JsonNode transactionSnapshot,

        JsonNode triggeredRules,

        JsonNode limitations,

        Instant evaluatedAt,

        String correlationId,

        Instant createdAt

) {
}