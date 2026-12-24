
package com.payshield.investigation.Services;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.payshield.investigation.Config.InvestigationProperties;
import com.payshield.investigation.Config.KafkaTopicProperties;
import com.payshield.investigation.DTO.Request.AlertCreatedEvent;
import com.payshield.investigation.DTO.Request.AlertCreatedPayload;
import com.payshield.investigation.DTO.Response.RiskEvaluatedEvent;
import com.payshield.investigation.DTO.Response.RiskEvaluatedPayload;
import com.payshield.investigation.Entity.Alert;
import com.payshield.investigation.Entity.AuditEvent;
import com.payshield.investigation.Entity.InvestigationCase;
import com.payshield.investigation.Entity.OutboxEvent;
import com.payshield.investigation.Enums.ActorType;
import com.payshield.investigation.Enums.AuditAction;
import com.payshield.investigation.Enums.RiskCategory;
import com.payshield.investigation.Exceptions.event.InvalidRiskEvaluatedEventException;
import com.payshield.investigation.Repository.AlertRepository;
import com.payshield.investigation.Repository.AuditEventRepository;
import com.payshield.investigation.Repository.InvestigationCaseRepository;
import com.payshield.investigation.Repository.OutboxEventRepository;
import com.payshield.investigation.Repository.ProcessedEventRepository;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

@Service
public class RiskEvaluatedIngestionService {

    private static final Logger log =
            LoggerFactory.getLogger(RiskEvaluatedIngestionService.class);

    private static final String EXPECTED_EVENT_TYPE = "RISK_EVALUATED";
    private static final String EXPECTED_AGGREGATE_TYPE = "TRANSACTION";

    private static final int SUPPORTED_SCHEMA_VERSION = 1;
    private static final int MAX_EVENT_SIZE_BYTES = 256 * 1024;

    private final ObjectMapper objectMapper;

    private final ProcessedEventRepository processedEventRepository;
    private final AlertRepository alertRepository;
    private final InvestigationCaseRepository caseRepository;
    private final AuditEventRepository auditEventRepository;
    private final OutboxEventRepository outboxEventRepository;

    private final InvestigationProperties investigationProperties;
    private final KafkaTopicProperties kafkaTopicProperties;

    public RiskEvaluatedIngestionService(
            ObjectMapper objectMapper,
            ProcessedEventRepository processedEventRepository,
            AlertRepository alertRepository,
            InvestigationCaseRepository caseRepository,
            AuditEventRepository auditEventRepository,
            OutboxEventRepository outboxEventRepository,
            InvestigationProperties investigationProperties,
            KafkaTopicProperties kafkaTopicProperties) {

        this.objectMapper = objectMapper;
        this.processedEventRepository = processedEventRepository;
        this.alertRepository = alertRepository;
        this.caseRepository = caseRepository;
        this.auditEventRepository = auditEventRepository;
        this.outboxEventRepository = outboxEventRepository;
        this.investigationProperties = investigationProperties;
        this.kafkaTopicProperties = kafkaTopicProperties;
    }

    // =========================================================
    // MAIN TRANSACTION
    // =========================================================

    @Transactional
    public void process(String rawMessage) {

        RiskEvaluatedEvent event = parseEvent(rawMessage);

        String correlationId = event.correlationId();

        try {

            // Establish MDC before validation so validation failures
            // can also be correlated in logs.
            if (correlationId != null && !correlationId.isBlank()) {
                MDC.put("correlationId", correlationId);
            }

            // Validate the complete event before any database write.
            List<String> triggeredRuleCodes = validateEvent(event);

            RiskEvaluatedPayload payload = event.payload();

            log.info(
                    "Processing risk evaluated event. eventId={}, transactionId={}, correlationId={}",
                    event.eventId(),
                    payload.transactionId(),
                    correlationId
            );

            // -------------------------------------------------
            // STEP 1: INSERT INBOX ROW
            // -------------------------------------------------

            int inserted = processedEventRepository.insertIfAbsent(
                    event.eventId(),
                    kafkaTopicProperties.riskEvaluated()
            );

            // Duplicate event: no further processing.
            if (inserted == 0) {

                log.debug(
                        "Duplicate risk evaluated event ignored. eventId={}, transactionId={}",
                        event.eventId(),
                        payload.transactionId()
                );

                return;
            }

            log.info(
                    "Event successfully recorded in inbox. eventId={}, transactionId={}",
                    event.eventId(),
                    payload.transactionId()
            );

            // -------------------------------------------------
            // STEP 2: CHECK ALERT THRESHOLD
            // -------------------------------------------------

            RiskCategory category =
                    RiskCategory.valueOf(payload.riskCategory());

            RiskCategory threshold =
                    investigationProperties.alertThreshold();

            if (category.compareTo(threshold) < 0) {

                log.info(
                        "Risk event recorded below alert threshold. eventId={}, transactionId={}, category={}, threshold={}",
                        event.eventId(),
                        payload.transactionId(),
                        category,
                        threshold
                );

                return;
            }

            // -------------------------------------------------
            // STEP 3: CHECK EXISTING ALERT
            // -------------------------------------------------

            if (alertRepository.existsByTransactionId(
                    payload.transactionId())) {

                log.info(
                        "Alert already exists for transaction. eventId={}, transactionId={}",
                        event.eventId(),
                        payload.transactionId()
                );

                return;
            }

            // -------------------------------------------------
            // STEP 4: CREATE ALERT
            // -------------------------------------------------

            Alert alert = new Alert(
                    payload.transactionId(),
                    payload.riskResultId(),
                    payload.sourceEventId(),
                    payload.customerRef(),
                    payload.riskScore(),
                    category,
                    payload.rulesetVersion(),
                    payload.transactionSnapshot(),
                    payload.triggeredRules(),
                    payload.limitations(),
                    payload.evaluatedAt(),
                    correlationId
            );

            alert = alertRepository.saveAndFlush(alert);

            log.info(
                    "Alert created. alertId={}, transactionId={}",
                    alert.getId(),
                    alert.getTransactionId()
            );

            // -------------------------------------------------
            // STEP 5: CREATE OPEN UNASSIGNED CASE
            // -------------------------------------------------

            InvestigationCase investigationCase =
                    new InvestigationCase(alert);

            investigationCase =
                    caseRepository.saveAndFlush(investigationCase);

            log.info(
                    "Investigation case created. caseId={}, alertId={}, status={}",
                    investigationCase.getId(),
                    alert.getId(),
                    investigationCase.getStatus()
            );

            // -------------------------------------------------
            // STEP 6: CREATE SYSTEM AUDIT EVENT
            // -------------------------------------------------

            JsonNode auditDetails = buildAuditDetails(
                    alert,
                    investigationCase,
                    triggeredRuleCodes
            );

            AuditEvent auditEvent = new AuditEvent(
                    investigationCase,
                    null,
                    ActorType.SYSTEM,
                    AuditAction.CASE_CREATED,
                    auditDetails,
                    correlationId
            );

            auditEventRepository.save(auditEvent);

            // -------------------------------------------------
            // STEP 7: CREATE ALERT CREATED OUTBOX EVENT
            // -------------------------------------------------

            UUID outboxEventId = UUID.randomUUID();

            Instant eventCreatedAt = Instant.now();

            AlertCreatedPayload alertCreatedPayload =
                    new AlertCreatedPayload(
                            alert.getId(),
                            investigationCase.getId(),
                            alert.getTransactionId(),
                            alert.getCustomerRef(),
                            alert.getRiskScore(),
                            alert.getRiskCategory().name(),
                            alert.getRulesetVersion(),
                            triggeredRuleCodes,
                            investigationCase.getStatus().name()
                    );

            AlertCreatedEvent alertCreatedEvent =
                    new AlertCreatedEvent(
                            outboxEventId,
                            "ALERT_CREATED",
                            1,
                            "ALERT",
                            alert.getId(),
                            correlationId,
                            eventCreatedAt,
                            alertCreatedPayload
                    );

            JsonNode outboxPayload =
                    objectMapper.valueToTree(alertCreatedEvent);

            OutboxEvent outboxEvent = new OutboxEvent(
                    outboxEventId,
                    "ALERT",
                    alert.getId(),
                    alert.getCustomerRef(),
                    "ALERT_CREATED",
                    kafkaTopicProperties.alertCreated(),
                    1,
                    correlationId,
                    outboxPayload
            );

            outboxEventRepository.save(outboxEvent);

            log.info(
                    "Alert creation transaction completed. alertId={}, caseId={}, transactionId={}, outboxEventId={}",
                    alert.getId(),
                    investigationCase.getId(),
                    alert.getTransactionId(),
                    outboxEventId
            );

        } finally {

            // Always clear MDC because Kafka consumer threads are reused.
            MDC.remove("correlationId");
        }
    }

    // =========================================================
    // AUDIT DETAILS
    // =========================================================

    private JsonNode buildAuditDetails(
            Alert alert,
            InvestigationCase investigationCase,
            List<String> triggeredRuleCodes) {

        ObjectNode details = objectMapper.createObjectNode();

        details.put("alertId", alert.getId().toString());

        details.put(
                "transactionId",
                alert.getTransactionId().toString()
        );

        details.put("riskScore", alert.getRiskScore());

        details.put(
                "riskCategory",
                alert.getRiskCategory().name()
        );

        details.put(
                "rulesetVersion",
                alert.getRulesetVersion()
        );

        details.put(
                "caseId",
                investigationCase.getId().toString()
        );

        ArrayNode ruleCodes =
                details.putArray("triggeredRuleCodes");

        for (String code : triggeredRuleCodes) {
            ruleCodes.add(code);
        }

        return details;
    }

    // =========================================================
    // EVENT PARSING
    // =========================================================

    private RiskEvaluatedEvent parseEvent(String rawMessage) {

        if (rawMessage == null || rawMessage.isBlank()) {

            throw new InvalidRiskEvaluatedEventException(
                    "Event message cannot be empty"
            );
        }

        int messageSize = rawMessage.getBytes(
                StandardCharsets.UTF_8
        ).length;

        if (messageSize > MAX_EVENT_SIZE_BYTES) {

            throw new InvalidRiskEvaluatedEventException(
                    "Event message exceeds maximum allowed size"
            );
        }

        try {

            RiskEvaluatedEvent event = objectMapper.readValue(
                    rawMessage,
                    RiskEvaluatedEvent.class
            );

            if (event == null) {
                throw new InvalidRiskEvaluatedEventException(
                        "Event cannot be null"
                );
            }

            return event;

        } catch (JacksonException exception) {

            throw new InvalidRiskEvaluatedEventException(
                    "Unable to parse risk evaluated event",
                    exception
            );
        }
    }

    // =========================================================
    // EVENT VALIDATION
    // =========================================================

    private List<String> validateEvent(RiskEvaluatedEvent event) {

        if (event.eventId() == null) {

            throw new InvalidRiskEvaluatedEventException(
                    "Event ID is required and must be a valid UUID"
            );
        }

        if (!EXPECTED_EVENT_TYPE.equals(event.eventType())) {

            throw new InvalidRiskEvaluatedEventException(
                    "Unsupported event type"
            );
        }

        if (event.schemaVersion() == null
                || event.schemaVersion() != SUPPORTED_SCHEMA_VERSION) {

            throw new InvalidRiskEvaluatedEventException(
                    "Unsupported event schema version"
            );
        }

        if (!EXPECTED_AGGREGATE_TYPE.equals(event.aggregateType())) {

            throw new InvalidRiskEvaluatedEventException(
                    "Unsupported aggregate type"
            );
        }

        if (event.aggregateId() == null || event.createdAt() == null) {

            throw new InvalidRiskEvaluatedEventException(
                    "Aggregate ID and event creation time are required"
            );
        }

        if (event.correlationId() == null
                || event.correlationId().isBlank()
                || event.correlationId().length() > 64) {

            throw new InvalidRiskEvaluatedEventException(
                    "Valid correlation ID is required"
            );
        }

        if (event.payload() == null) {

            throw new InvalidRiskEvaluatedEventException(
                    "Event payload is required"
            );
        }

        List<String> ruleCodes =
                validatePayload(event.payload());

        if (!event.aggregateId().equals(
                event.payload().transactionId())) {

            throw new InvalidRiskEvaluatedEventException(
                    "Aggregate ID does not match transaction ID"
            );
        }

        return ruleCodes;
    }

    private List<String> validatePayload(RiskEvaluatedPayload payload) {

        if (payload.transactionId() == null
                || payload.sourceEventId() == null
                || payload.riskResultId() == null) {

            throw new InvalidRiskEvaluatedEventException(
                    "Transaction ID, source event ID and risk result ID are required"
            );
        }

        if (payload.customerRef() == null
                || payload.customerRef().isBlank()
                || payload.customerRef().length() > 64) {

            throw new InvalidRiskEvaluatedEventException(
                    "Valid customer reference is required"
            );
        }

        if (payload.riskScore() == null
                || payload.riskScore() < 0
                || payload.riskScore() > 100) {

            throw new InvalidRiskEvaluatedEventException(
                    "Risk score must be between 0 and 100"
            );
        }

        if (payload.riskCategory() == null) {

            throw new InvalidRiskEvaluatedEventException(
                    "Risk category is required"
            );
        }

        try {

            RiskCategory.valueOf(payload.riskCategory());

        } catch (IllegalArgumentException exception) {

            throw new InvalidRiskEvaluatedEventException(
                    "Unsupported risk category",
                    exception
            );
        }

        if (payload.rulesetVersion() == null
                || payload.rulesetVersion() < 1
                || payload.evaluatedAt() == null) {

            throw new InvalidRiskEvaluatedEventException(
                    "Valid ruleset version and evaluation time are required"
            );
        }

        validateJsonObject(
                payload.transactionSnapshot(),
                "Transaction snapshot"
        );

        validateJsonArray(
                payload.triggeredRules(),
                "Triggered rules"
        );

        validateJsonArray(
                payload.limitations(),
                "Limitations"
        );

        // Validate every rule before any database operation.
        // Return the codes so they can be reused later.
        return extractTriggeredRuleCodes(
                payload.triggeredRules()
        );
    }

    // =========================================================
    // JSON VALIDATION
    // =========================================================

    private void validateJsonObject(
            JsonNode node,
            String fieldName) {

        if (node == null || !node.isObject()) {

            throw new InvalidRiskEvaluatedEventException(
                    fieldName + " must be a JSON object"
            );
        }
    }

    private void validateJsonArray(
            JsonNode node,
            String fieldName) {

        if (node == null || !node.isArray()) {

            throw new InvalidRiskEvaluatedEventException(
                    fieldName + " must be a JSON array"
            );
        }
    }

    // =========================================================
    // TRIGGERED RULE VALIDATION AND EXTRACTION
    // =========================================================

    private List<String> extractTriggeredRuleCodes(
            JsonNode triggeredRules) {

        List<String> ruleCodes = new ArrayList<>();

        for (JsonNode rule : triggeredRules) {

            if (rule == null || !rule.isObject()) {

                throw new InvalidRiskEvaluatedEventException(
                        "Each triggered rule must be a JSON object"
                );
            }

            JsonNode codeNode = rule.get("ruleCode");

            if (codeNode == null
                    || !codeNode.isString()
                    || codeNode.stringValue().isBlank()) {

                throw new InvalidRiskEvaluatedEventException(
                        "Triggered rule must contain a valid ruleCode"
                );
            }

            ruleCodes.add(codeNode.stringValue());
        }

        return List.copyOf(ruleCodes);
    }
}
