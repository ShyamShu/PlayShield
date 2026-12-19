
package com.payshield.risk.DTO.Event;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record RiskEvaluatedPayload(
    UUID transactionId,
    UUID sourceEventId,
    UUID riskResultId,
    String customerRef,
    Integer riskScore,
    String riskCategory,
    Integer rulesetVersion,
    Instant evaluatedAt,
    List<TriggeredRulePayload> triggeredRules
) {

    public record TriggeredRulePayload(

            String ruleCode,

            String severity,

            Integer points

    ) {
    }
}
