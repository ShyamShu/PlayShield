
package com.payshield.risk.DTO.Response;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import com.payshield.risk.Enums.PaymentChannel;
import com.payshield.risk.Enums.PaymentStatus;
import com.payshield.risk.Enums.TransactionType;

public record TransactionSnapshotResponse(
        UUID transactionId,
        String merchantRef,
        BigDecimal amount,
        String currency,
        TransactionType transactionType,
        PaymentStatus paymentStatus,
        PaymentChannel channel,
        String deviceRef,
        Instant occurredAt
) {
}
