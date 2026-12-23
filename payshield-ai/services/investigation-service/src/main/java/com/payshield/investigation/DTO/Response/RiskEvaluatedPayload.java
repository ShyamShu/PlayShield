package com.payshield.investigation.DTO.Response;

import java.time.Instant;
import java.util.UUID;

import tools.jackson.databind.JsonNode;

public record RiskEvaluatedPayload(
        UUID transactionId,
        UUID sourceEventId,
        UUID riskResultId,
        String customerRef,
        JsonNode transaction,
        Integer riskScore,
        String riskCategory,
        Integer rulesetVersion,
        Instant evaluatedAt,
        JsonNode triggeredRules,
        JsonNode limitations
) {
}