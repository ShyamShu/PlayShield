package com.payshield.risk.DTO.Event;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import com.fasterxml.jackson.databind.JsonNode;

public record RiskEvaluatedPayload(
        UUID transactionId,
        UUID sourceEventId,
        UUID riskResultId,
        String customerRef,
        TransactionSnapshot transaction,
        Integer riskScore,
        String riskCategory,
        Integer rulesetVersion,
        Instant evaluatedAt,
        List<TriggeredRulePayload> triggeredRules,
        JsonNode limitations
) {

    public record TransactionSnapshot(
            String merchantRef,
            String amount,
            String currency,
            String transactionType,
            String paymentStatus,
            String channel,
            String deviceRef,
            Instant occurredAt
    ) {
    }

    public record TriggeredRulePayload(
            String ruleCode,
            String severity,
            Integer points,
            JsonNode evidence
    ) {
    }
}
