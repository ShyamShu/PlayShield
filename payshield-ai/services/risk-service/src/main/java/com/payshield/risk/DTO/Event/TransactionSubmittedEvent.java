
package com.payshield.risk.DTO.Event;
import java.time.Instant;
import java.util.UUID;

public record TransactionSubmittedEvent(

        UUID eventId,

        UUID transactionId,

        String customerRef,

        String merchantRef,

        String amount,

        String currency,

        String transactionType,

        String paymentStatus,

        String channel,

        String deviceRef,

        Instant occurredAt,

        String correlationId,

        Integer schemaVersion

) {
}
