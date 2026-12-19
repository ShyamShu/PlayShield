
package com.payshield.risk.Services;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.payshield.risk.DTO.Event.RiskEvaluatedEvent;
import com.payshield.risk.DTO.Event.RiskEvaluatedPayload;
import com.payshield.risk.DTO.Risk.RuleEvaluationResult;
import com.payshield.risk.Entity.OutboxEvent;
import com.payshield.risk.Entity.RiskResult;
import com.payshield.risk.Entity.RuleVersion;
import com.payshield.risk.Entity.RulesetVersion;
import com.payshield.risk.Entity.TransactionHistory;
import com.payshield.risk.Entity.TriggeredRule;
import com.payshield.risk.Enums.RiskCategory;
import com.payshield.risk.Repository.OutboxEventRepository;
import com.payshield.risk.Repository.RiskResultRepository;
import com.payshield.risk.Repository.RuleVersionRepository;
import com.payshield.risk.Repository.RulesetVersionRepository;
import com.payshield.risk.Repository.TriggeredRuleRepository;
import com.payshield.risk.Services.Rule.HighValueRuleEvaluator;
import com.payshield.risk.Services.Rule.VelocityRuleEvaluator;

@Service
public class RiskScoringService {

    private static final Logger log =
            LoggerFactory.getLogger(RiskScoringService.class);

    private final RiskResultRepository riskResultRepository;
    private final TriggeredRuleRepository triggeredRuleRepository;
    private final RulesetVersionRepository rulesetVersionRepository;
    private final RuleVersionRepository ruleVersionRepository;

    private final HighValueRuleEvaluator highValueRuleEvaluator;
    private final VelocityRuleEvaluator velocityRuleEvaluator;

    private final OutboxEventRepository outboxEventRepository;
    private final ObjectMapper objectMapper;

    public RiskScoringService(
            RiskResultRepository riskResultRepository,
            TriggeredRuleRepository triggeredRuleRepository,
            RulesetVersionRepository rulesetVersionRepository,
            RuleVersionRepository ruleVersionRepository,
            HighValueRuleEvaluator highValueRuleEvaluator,
            VelocityRuleEvaluator velocityRuleEvaluator,
            OutboxEventRepository outboxEventRepository,
            ObjectMapper objectMapper) {

        this.riskResultRepository = riskResultRepository;
        this.triggeredRuleRepository = triggeredRuleRepository;
        this.rulesetVersionRepository = rulesetVersionRepository;
        this.ruleVersionRepository = ruleVersionRepository;
        this.highValueRuleEvaluator = highValueRuleEvaluator;
        this.velocityRuleEvaluator = velocityRuleEvaluator;
        this.outboxEventRepository = outboxEventRepository;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public RiskResult evaluate(
            TransactionHistory transaction,
            UUID sourceEventId,
            String correlationId) {

        // 1. Validate input.
        if (transaction == null
                || transaction.getTransactionId() == null
                || transaction.getEventId() == null
                || sourceEventId == null) {

            throw new IllegalArgumentException(
                    "Transaction and event identifiers are required"
            );
        }

        if (!transaction.getEventId().equals(sourceEventId)) {
            throw new IllegalArgumentException(
                    "Source event ID does not match transaction history"
            );
        }

        log.info(
                "Risk scoring started. transactionId={}, eventId={}",
                transaction.getTransactionId(),
                sourceEventId
        );

        // 2. Idempotency check.
        var existing = riskResultRepository.findByTransactionId(
                transaction.getTransactionId()
        );

        if (existing.isPresent()) {

            RiskResult previousResult = existing.get();

            if (!previousResult.getSourceEventId().equals(sourceEventId)) {
                throw new IllegalStateException(
                        "Transaction already has a risk result from another event"
                );
            }

            log.info(
                    "Existing risk result found. transactionId={}",
                    transaction.getTransactionId()
            );

            return previousResult;
        }

        if (riskResultRepository.findBySourceEventId(sourceEventId).isPresent()) {
            throw new IllegalStateException(
                    "Source event already has a risk result for another transaction"
            );
        }

        // 3. Load the latest ruleset.
        RulesetVersion ruleset = rulesetVersionRepository
                .findTopByOrderByVersionNoDesc()
                .orElseThrow(() -> new IllegalStateException(
                        "No ruleset version is configured"
                ));

        validateRuleset(ruleset);

        log.info(
                "Ruleset loaded. version={}, mediumThreshold={}, highThreshold={}",
                ruleset.getVersionNo(),
                ruleset.getMediumThreshold(),
                ruleset.getHighThreshold()
        );

        // 4. Load active rules.
        List<RuleVersion> activeRules =
                ruleVersionRepository
                        .findByRulesetVersion_VersionNoAndActiveTrue(
                                ruleset.getVersionNo()
                        );

        if (activeRules.isEmpty()) {
            throw new IllegalStateException(
                    "No active rules found for ruleset "
                            + ruleset.getVersionNo()
            );
        }

        log.info(
                "Active rules loaded. count={}, rules={}",
                activeRules.size(),
                activeRules.stream()
                        .map(rule -> rule.getRuleDefinition().getCode())
                        .toList()
        );

        // 5. Evaluate all active rules.
        int totalScore = 0;

        List<RuleEvaluationResult> triggeredResults =
                new ArrayList<>();

        for (RuleVersion ruleVersion : activeRules) {

            validateRuleConfiguration(ruleVersion);

            String ruleCode =
                    ruleVersion.getRuleDefinition().getCode();

            RuleEvaluationResult evaluationResult;

            switch (ruleCode) {

                case "HIGH_VALUE" ->
                        evaluationResult = highValueRuleEvaluator.evaluate(
                                transaction,
                                ruleVersion
                        );

                case "VELOCITY" ->
                        evaluationResult = velocityRuleEvaluator.evaluate(
                                transaction,
                                ruleVersion
                        );

                default -> throw new IllegalStateException(
                        "Evaluator not implemented for active rule: "
                                + ruleCode
                );
            }

            log.info(
                    "Rule evaluated. code={}, triggered={}, points={}",
                    ruleCode,
                    evaluationResult.triggered(),
                    ruleVersion.getPoints()
            );

            if (evaluationResult.triggered()) {

                totalScore += ruleVersion.getPoints();

                triggeredResults.add(evaluationResult);
            }
        }

        // 6. Cap the score at 100.
        totalScore = Math.min(totalScore, 100);

        // 7. Determine risk category.
        RiskCategory category = determineCategory(
                totalScore,
                ruleset
        );

        log.info(
                "Final risk score calculated. transactionId={}, score={}, category={}",
                transaction.getTransactionId(),
                totalScore,
                category
        );

        // 8. Create RiskResult.
        RiskResult riskResult = new RiskResult(
                transaction.getTransactionId(),
                sourceEventId,
                transaction.getCustomerRef(),
                totalScore,
                category,
                ruleset,
                JsonNodeFactory.instance.arrayNode(),
                correlationId
        );

        riskResult = riskResultRepository.save(riskResult);

        log.info(
                "Risk result saved. id={}, transactionId={}, score={}, category={}",
                riskResult.getId(),
                riskResult.getTransactionId(),
                riskResult.getScore(),
                riskResult.getCategory()
        );

        // 9. Persist all triggered rules.
        List<TriggeredRule> rulesToSave = new ArrayList<>();

        for (RuleEvaluationResult result : triggeredResults) {

            RuleVersion ruleVersion = result.ruleVersion();

            TriggeredRule triggeredRule = new TriggeredRule(
                    riskResult,
                    ruleVersion.getRuleDefinition(),
                    ruleVersion.getSeverity(),
                    ruleVersion.getPoints(),
                    result.evidence()
            );

            rulesToSave.add(triggeredRule);
        }

        List<TriggeredRule> savedTriggeredRules =
                triggeredRuleRepository.saveAll(rulesToSave);

        log.info(
                "Triggered rules saved. transactionId={}, count={}",
                transaction.getTransactionId(),
                savedTriggeredRules.size()
        );

        // 10. Create and persist the risk evaluated event.
        createRiskEvaluatedOutboxEvent(
                transaction,
                riskResult,
                savedTriggeredRules,
                correlationId
        );

        log.info(
                "Risk scoring completed. transactionId={}, score={}, category={}, triggeredRules={}",
                transaction.getTransactionId(),
                totalScore,
                category,
                savedTriggeredRules.size()
        );

        return riskResult;
    }

    private void validateRuleset(RulesetVersion ruleset) {

        Integer medium = ruleset.getMediumThreshold();
        Integer high = ruleset.getHighThreshold();

        if (medium == null
                || high == null
                || medium <= 0
                || high <= medium
                || high > 100) {

            throw new IllegalStateException(
                    "Invalid ruleset threshold configuration: "
                            + ruleset.getVersionNo()
            );
        }
    }

    private void validateRuleConfiguration(RuleVersion ruleVersion) {

        if (ruleVersion == null
                || ruleVersion.getRuleDefinition() == null
                || ruleVersion.getRuleDefinition().getCode() == null
                || ruleVersion.getSeverity() == null
                || ruleVersion.getPoints() == null
                || ruleVersion.getPoints() < 0
                || ruleVersion.getPoints() > 100
                || ruleVersion.getParams() == null) {

            throw new IllegalStateException(
                    "Invalid active rule configuration"
            );
        }
    }

    private RiskCategory determineCategory(
            int score,
            RulesetVersion ruleset) {

        if (score >= ruleset.getHighThreshold()) {
            return RiskCategory.HIGH;
        }

        if (score >= ruleset.getMediumThreshold()) {
            return RiskCategory.MEDIUM;
        }

        return RiskCategory.LOW;
    }

    private void createRiskEvaluatedOutboxEvent(
            TransactionHistory transaction,
            RiskResult riskResult,
            List<TriggeredRule> triggeredRules,
            String correlationId) {

        // 1. Generate unique event ID.
        UUID eventId = UUID.randomUUID();

        // 2. Create triggered rule payloads.
        List<RiskEvaluatedPayload.TriggeredRulePayload> rulePayloads =
                triggeredRules.stream()
                        .map(rule ->
                                new RiskEvaluatedPayload.TriggeredRulePayload(
                                        rule.getRuleDefinition().getCode(),
                                        rule.getSeverity().name(),
                                        rule.getPoints(),
                                        rule.getEvidence()
                                )
                        )
                        .toList();

        // 3. Capture event creation time separately from evaluation time.
        Instant now = Instant.now();

        RiskEvaluatedPayload.TransactionSnapshot transactionSnapshot =
                new RiskEvaluatedPayload.TransactionSnapshot(
                        transaction.getMerchantRef(),
                        transaction.getAmount().toPlainString(),
                        transaction.getCurrency(),
                        transaction.getTransactionType().name(),
                        transaction.getPaymentStatus().name(),
                        transaction.getChannel().name(),
                        transaction.getDeviceRef(),
                        transaction.getOccurredAt()
                );

        // 4. Create business payload from persisted decision and transaction projection.
        RiskEvaluatedPayload payload = new RiskEvaluatedPayload(
                riskResult.getTransactionId(),
                riskResult.getSourceEventId(),
                riskResult.getId(),
                riskResult.getCustomerRef(),
                transactionSnapshot,
                riskResult.getScore(),
                riskResult.getCategory().name(),
                riskResult.getRulesetVersion().getVersionNo(),
                riskResult.getEvaluatedAt().toInstant(),
                rulePayloads,
                riskResult.getLimitations()
        );

        // 5. Create event envelope.
        RiskEvaluatedEvent event = new RiskEvaluatedEvent(
                eventId,
                "RISK_EVALUATED",
                1,
                "TRANSACTION",
                transaction.getTransactionId(),
                correlationId,
                now,
                payload
        );

        // 6. Convert event into Jackson 2 JSON tree.
        JsonNode eventJson = objectMapper.valueToTree(event);

        // 7. Create outbox entity.
        OutboxEvent outboxEvent = new OutboxEvent(
                "TRANSACTION",
                transaction.getTransactionId(),
                transaction.getCustomerRef(),
                "RISK_EVALUATED",
                1,
                correlationId,
                eventJson
        );

        // 8. Use the same ID for the outbox row and event envelope.
        outboxEvent.setId(eventId);

        // 9. Persist outbox event.
        outboxEventRepository.save(outboxEvent);

        log.info(
                "Risk evaluated event added to outbox. eventId={}, transactionId={}, score={}, category={}",
                eventId,
                transaction.getTransactionId(),
                riskResult.getScore(),
                riskResult.getCategory()
        );
    }
}
