
package com.payshield.risk.DTO.Response;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import com.payshield.risk.Enums.RiskCategory;

import tools.jackson.databind.JsonNode;
public record RiskResultResponse(
        UUID transactionId,
        String customerRef,
        UUID sourceEventId,
        UUID riskResultId,
        Integer riskScore,
        RiskCategory riskCategory,
        Integer rulesetVersion,
        Instant evaluatedAt,
        String correlationId,
        JsonNode limitations,
        TransactionSnapshotResponse transaction,
        List<TriggeredRuleResponse> triggeredRules
) {
}
