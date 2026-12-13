package com.payshield.risk.DTO.Risk;

import com.fasterxml.jackson.databind.JsonNode;
import com.payshield.risk.Entity.RuleVersion;

public record RuleEvaluationResult(
        RuleVersion ruleVersion,
        boolean triggered,
        JsonNode evidence
) {
}