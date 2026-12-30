
package com.payshield.investigation.DTO.Request;

import java.time.Instant;
import java.util.UUID;

public record InvestigationUpdatedEvent(

        UUID eventId,

        String eventType,

        Integer schemaVersion,

        String aggregateType,

        UUID aggregateId,

        String correlationId,

        Instant createdAt,

        InvestigationUpdatedPayload payload

) {}
