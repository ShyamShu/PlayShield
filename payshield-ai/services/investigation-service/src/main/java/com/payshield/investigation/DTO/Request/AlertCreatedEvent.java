package com.payshield.investigation.DTO.Request;



import java.time.Instant;
import java.util.UUID;

public record AlertCreatedEvent(
        UUID eventId,
        String eventType,
        Integer schemaVersion,
        String aggregateType,
        UUID aggregateId,
        String correlationId,
        Instant createdAt,
        AlertCreatedPayload payload
) {}

