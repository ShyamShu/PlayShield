package com.payshield.investigation.DTO.Response;

import java.time.Instant;
import java.util.UUID;

public record RiskEvaluatedEvent(
        UUID eventId,
        String eventType,
        Integer schemaVersion,
        String aggregateType,
        UUID aggregateId,
        String correlationId,
        Instant createdAt,
        RiskEvaluatedPayload payload
) {
}