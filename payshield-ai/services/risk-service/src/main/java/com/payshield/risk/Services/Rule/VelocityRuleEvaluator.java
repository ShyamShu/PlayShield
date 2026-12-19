
package com.payshield.risk.Services.Rule;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import org.springframework.stereotype.Component;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.payshield.risk.DTO.Risk.RuleEvaluationResult;
import com.payshield.risk.Entity.RuleVersion;
import com.payshield.risk.Entity.TransactionHistory;
import com.payshield.risk.Repository.TransactionHistoryRepository;

@Component
public class VelocityRuleEvaluator {

    private static final String RULE_CODE = "VELOCITY";

    private final TransactionHistoryRepository transactionHistoryRepository;

    public VelocityRuleEvaluator(
            TransactionHistoryRepository transactionHistoryRepository) {
        this.transactionHistoryRepository = transactionHistoryRepository;
    }

    public RuleEvaluationResult evaluate(
            TransactionHistory transaction,
            RuleVersion ruleVersion) {

        // 1. Validate transaction.
        if (transaction == null
                || transaction.getTransactionId() == null
                || transaction.getCustomerRef() == null
                || transaction.getOccurredAt() == null) {

            throw new IllegalArgumentException(
                    "Incomplete transaction for VELOCITY evaluation"
            );
        }

        // 2. Validate rule identity.
        if (ruleVersion == null
                || ruleVersion.getRuleDefinition() == null
                || !RULE_CODE.equals(
                        ruleVersion.getRuleDefinition().getCode())) {

            throw new IllegalArgumentException(
                    "Invalid rule supplied to VELOCITY evaluator"
            );
        }

        // 3. Read rule parameters.
        JsonNode params = ruleVersion.getParams();

        if (params == null || !params.isObject()) {
            throw new IllegalStateException(
                    "VELOCITY params must be a JSON object"
            );
        }

        JsonNode windowNode = params.get("windowMinutes");
        JsonNode minCountNode = params.get("minCount");

        if (windowNode == null
                || !windowNode.isIntegralNumber()
                || !windowNode.canConvertToInt()
                || minCountNode == null
                || !minCountNode.isIntegralNumber()
                || !minCountNode.canConvertToInt()) {

            throw new IllegalStateException(
                    "Invalid VELOCITY rule parameters"
            );
        }

        int windowMinutes = windowNode.asInt();
        int minCount = minCountNode.asInt();

        if (windowMinutes <= 0 || minCount <= 0) {
            throw new IllegalStateException(
                    "VELOCITY window and minimum count must be positive"
            );
        }

        // 4. Calculate the event-time window.
        Instant endTime = transaction.getOccurredAt();

        Instant startTime = endTime.minus(
                windowMinutes,
                ChronoUnit.MINUTES
        );

        // 5. Count transactions, including the current transaction.
        long transactionCount =
                transactionHistoryRepository.countCustomerTransactions(
                        transaction.getCustomerRef(),
                        startTime,
                        endTime
                );

        // 6. Evaluate the rule.
        boolean triggered = transactionCount >= minCount;

        // 7. Generate evidence.
        ObjectNode evidence =
                JsonNodeFactory.instance.objectNode();

        evidence.put("ruleCode", RULE_CODE);
        evidence.put("customerRef", transaction.getCustomerRef());
        evidence.put("transactionId",
                transaction.getTransactionId().toString());
        evidence.put("windowMinutes", windowMinutes);
        evidence.put("windowStart", startTime.toString());
        evidence.put("windowEnd", endTime.toString());
        evidence.put("observedTransactionCount", transactionCount);
        evidence.put("minimumCount", minCount);
        evidence.put("currentTransactionIncluded", true);
        evidence.put("comparison", "GREATER_THAN_OR_EQUAL");

        // 8. Return result.
        return new RuleEvaluationResult(
                ruleVersion,
                triggered,
                evidence
        );
    }
}
