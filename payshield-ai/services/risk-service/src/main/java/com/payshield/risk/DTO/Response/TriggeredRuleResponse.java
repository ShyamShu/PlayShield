
package com.payshield.risk.DTO.Response;

import com.payshield.risk.Enums.RuleSeverity;

import tools.jackson.databind.JsonNode;
public record TriggeredRuleResponse(
        String ruleCode,
        String ruleName,
        String description,
        RuleSeverity severity,
        Integer points,
        JsonNode evidence
) {
}
