
package com.payshield.risk.Services.Rule;

import java.math.BigDecimal;

import org.springframework.stereotype.Component;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.payshield.risk.DTO.Risk.RuleEvaluationResult;
import com.payshield.risk.Entity.RuleVersion;
import com.payshield.risk.Entity.TransactionHistory;

@Component
public class HighValueRuleEvaluator {

    private static final String RULE_CODE = "HIGH_VALUE";

    public RuleEvaluationResult evaluate(
            TransactionHistory transaction,
            RuleVersion ruleVersion) {

        if (transaction == null
                || transaction.getAmount() == null
                || transaction.getCurrency() == null) {
            throw new IllegalArgumentException(
                    "Transaction data is incomplete"
            );
        }

        if (ruleVersion == null
                || ruleVersion.getRuleDefinition() == null
                || !RULE_CODE.equals(
                        ruleVersion.getRuleDefinition().getCode())) {
            throw new IllegalArgumentException(
                    "Invalid rule version supplied to HIGH_VALUE evaluator"
            );
        }

        JsonNode params = ruleVersion.getParams();

        if (params == null || !params.isObject()) {
            throw new IllegalStateException(
                    "HIGH_VALUE params must be a JSON object"
            );
        }

        JsonNode thresholdNode = params.get("threshold");
        JsonNode currencyNode = params.get("currency");

        if (thresholdNode == null || !thresholdNode.isNumber()
                || currencyNode == null || !currencyNode.isTextual()) {
            throw new IllegalStateException(
                    "Invalid HIGH_VALUE rule configuration"
            );
        }

        BigDecimal threshold = thresholdNode.decimalValue();
        String configuredCurrency = currencyNode.asText();

        if (threshold.compareTo(BigDecimal.ZERO) <= 0
                || !configuredCurrency.matches("[A-Z]{3}")) {
            throw new IllegalStateException(
                    "Invalid HIGH_VALUE threshold or currency"
            );
        }

        BigDecimal transactionAmount = transaction.getAmount();
        String transactionCurrency = transaction.getCurrency();

        boolean triggered =
                configuredCurrency.equals(transactionCurrency)
                && transactionAmount.compareTo(threshold) >= 0;

        ObjectNode evidence =
                JsonNodeFactory.instance.objectNode();

        evidence.put("ruleCode", RULE_CODE);
        evidence.put("transactionAmount", transactionAmount);
        evidence.put("transactionCurrency", transactionCurrency);
        evidence.put("configuredThreshold", threshold);
        evidence.put("configuredCurrency", configuredCurrency);
        evidence.put("comparison", "GREATER_THAN_OR_EQUAL");

        return new RuleEvaluationResult(
                ruleVersion,
                triggered,
                evidence
        );
    }
}
