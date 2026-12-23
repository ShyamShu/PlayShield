package com.payshield.investigation.Services;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.payshield.investigation.DTO.Response.RiskEvaluatedEvent;
import com.payshield.investigation.DTO.Response.RiskEvaluatedPayload;
import com.payshield.investigation.Enums.RiskCategory;
import com.payshield.investigation.Exceptions.event.InvalidRiskEvaluatedEventException;
import com.payshield.investigation.Repository.ProcessedEventRepository;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@Service
public class RiskEvaluatedIngestionService {

    private static final Logger log
            = LoggerFactory.getLogger(RiskEvaluatedIngestionService.class);

    private static final String SOURCE_TOPIC = "risk-evaluated";

    private static final String EXPECTED_EVENT_TYPE = "RISK_EVALUATED";

    private static final String EXPECTED_AGGREGATE_TYPE = "TRANSACTION";

    private static final int SUPPORTED_SCHEMA_VERSION = 1;

    // Protect the consumer from excessively large messages.
    private static final int MAX_EVENT_SIZE_BYTES = 256 * 1024;

    private final ObjectMapper objectMapper;

    private final ProcessedEventRepository processedEventRepository;

    @Value("${payshield.investigation.alert-threshold:MEDIUM}")
    private String alertThreshold;

    public RiskEvaluatedIngestionService(
            ObjectMapper objectMapper,
            ProcessedEventRepository processedEventRepository) {

        this.objectMapper = objectMapper;
        this.processedEventRepository = processedEventRepository;
    }

    @Transactional
    public void process(String rawMessage) {

        RiskEvaluatedEvent event = parseEvent(rawMessage);

        validateEvent(event);

        String correlationId = event.correlationId();

        try {

            MDC.put("correlationId", correlationId);

            RiskEvaluatedPayload payload = event.payload();

            log.info(
                    "Processing risk evaluated event. eventId={}, transactionId={}, correlationId={}",
                    event.eventId(),
                    payload.transactionId(),
                    correlationId
            );

            // Step 1: Atomically insert the event into the inbox.
            int inserted = processedEventRepository.insertIfAbsent(
                    event.eventId(),
                    SOURCE_TOPIC
            );

            // Step 2: Ignore duplicates.
            if (inserted == 0) {

                log.debug(
                        "Duplicate risk evaluated event ignored. eventId={}, transactionId={}, correlationId={}",
                        event.eventId(),
                        payload.transactionId(),
                        correlationId
                );

                return;
            }

            log.info(
                    "Event successfully recorded in inbox. eventId={}, transactionId={}",
                    event.eventId(),
                    payload.transactionId()
            );

            // Step 3: Inbox-only stage.
            // Alert and case creation will be added after inbox behaviour
            // has been tested independently.
            if (!shouldCreateAlert(payload.riskCategory())) {

                log.info(
                        "Risk event recorded below alert threshold. eventId={}, transactionId={}, category={}",
                        event.eventId(),
                        payload.transactionId(),
                        payload.riskCategory()
                );

                return;
            }

            log.info(
                    "Inbox processing completed. eventId={}, transactionId={}, correlationId={}",
                    event.eventId(),
                    payload.transactionId(),
                    correlationId
            );

        } finally {
            MDC.remove("correlationId");
        }
    }

    private RiskEvaluatedEvent parseEvent(String rawMessage) {

        if (rawMessage == null || rawMessage.isBlank()) {
            throw new InvalidRiskEvaluatedEventException(
                    "Event message cannot be empty"
            );
        }

        int messageSize = rawMessage.getBytes(
                java.nio.charset.StandardCharsets.UTF_8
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

    private void validateEvent(RiskEvaluatedEvent event) {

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

        if (event.schemaVersion() == null) {
            throw new InvalidRiskEvaluatedEventException(
                    "Schema version is required"
            );
        }

        if (event.schemaVersion() > SUPPORTED_SCHEMA_VERSION) {
            throw new InvalidRiskEvaluatedEventException(
                    "Event schema version is newer than the supported version"
            );
        }

        if (event.schemaVersion() != SUPPORTED_SCHEMA_VERSION) {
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

        validatePayload(event.payload());

        if (!event.aggregateId().equals(event.payload().transactionId())) {
            throw new InvalidRiskEvaluatedEventException(
                    "Aggregate ID does not match transaction ID"
            );
        }
    }

    private void validatePayload(RiskEvaluatedPayload payload) {

        if (payload.transactionId() == null) {
            throw new InvalidRiskEvaluatedEventException(
                    "Transaction ID is required and must be a valid UUID"
            );
        }

        if (payload.sourceEventId() == null
                || payload.riskResultId() == null) {

            throw new InvalidRiskEvaluatedEventException(
                    "Source event ID and risk result ID are required"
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
                payload.transaction(),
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
    }

    private void validateJsonObject(JsonNode node, String fieldName) {

        if (node == null || !node.isObject()) {
            throw new InvalidRiskEvaluatedEventException(
                    fieldName + " must be a JSON object"
            );
        }
    }

    private void validateJsonArray(JsonNode node, String fieldName) {

        if (node == null || !node.isArray()) {
            throw new InvalidRiskEvaluatedEventException(
                    fieldName + " must be a JSON array"
            );
        }
    }

    private boolean shouldCreateAlert(String riskCategory) {

        RiskCategory actual = RiskCategory.valueOf(riskCategory);
        RiskCategory threshold = RiskCategory.valueOf(alertThreshold);

        return actual.ordinal() >= threshold.ordinal();
    }
}
