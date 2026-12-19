
package com.payshield.risk.DTO.Event;
import java.time.Instant;
import java.util.UUID;

public record TransactionSubmittedEvent(

        UUID eventId,

        String eventType,

        Integer schemaVersion,

        String aggregateType,

        UUID aggregateId,

        String correlationId,

        Instant createdAt,

        TransactionSubmittedPayload payload

) {
}
