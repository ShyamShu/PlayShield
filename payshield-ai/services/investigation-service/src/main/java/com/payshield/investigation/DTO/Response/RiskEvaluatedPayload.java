
package com.payshield.investigation.DTO.Response;

import java.time.Instant;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonProperty;

import tools.jackson.databind.JsonNode;

public record RiskEvaluatedPayload(
        UUID transactionId,
        UUID sourceEventId,
        UUID riskResultId,
        String customerRef,

        @JsonProperty("transaction")
        JsonNode transactionSnapshot,

        Integer riskScore,
        String riskCategory,
        Integer rulesetVersion,
        Instant evaluatedAt,
        JsonNode triggeredRules,
        JsonNode limitations
) {}
