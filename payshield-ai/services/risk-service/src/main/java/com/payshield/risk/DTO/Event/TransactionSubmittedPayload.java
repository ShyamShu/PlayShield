package com.payshield.risk.DTO.Event;


import java.time.Instant;
import java.util.UUID;

public record TransactionSubmittedPayload(

        UUID transactionId,

        String customerRef,

        String merchantRef,

        String amount,

        String currency,

        String transactionType,

        String paymentStatus,

        String channel,

        String deviceRef,

        String description,

        Instant occurredAt,

        String correlationId

) {
}

