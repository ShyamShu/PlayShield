package com.payshield.risk.Services;


import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.payshield.risk.DTO.Event.TransactionSubmittedEvent;
import com.payshield.risk.DTO.Event.TransactionSubmittedPayload;
import com.payshield.risk.Entity.TransactionHistory;
import com.payshield.risk.Enums.PaymentChannel;
import com.payshield.risk.Enums.PaymentStatus;
import com.payshield.risk.Enums.TransactionType;
import com.payshield.risk.Repository.ProcessedEventRepository;
import com.payshield.risk.Repository.TransactionHistoryRepository;

@Service
public class TransactionIngestionService {

    private static final String SOURCE_TOPIC = "transaction-submitted";

    private static final String EXPECTED_EVENT_TYPE =
            "TRANSACTION_SUBMITTED";

    private static final String EXPECTED_AGGREGATE_TYPE =
            "TRANSACTION";

    private static final int SUPPORTED_SCHEMA_VERSION = 1;

    private final ProcessedEventRepository processedEventRepository;
    private final TransactionHistoryRepository transactionHistoryRepository;

    public TransactionIngestionService(
            ProcessedEventRepository processedEventRepository,
            TransactionHistoryRepository transactionHistoryRepository) {

        this.processedEventRepository = processedEventRepository;
        this.transactionHistoryRepository = transactionHistoryRepository;
    }

    @Transactional
    public void process(TransactionSubmittedEvent event) {

        validateEvent(event);

        // Step 1: Atomically claim this event ID.
        int inserted = processedEventRepository.insertIfAbsent(
                event.eventId(),
                SOURCE_TOPIC
        );

        // Step 2: Duplicate event. Nothing more to process.
        if (inserted == 0) {
            return;
        }

        // Step 3: Convert the event payload to our entity.
        TransactionHistory history = toTransactionHistory(event);

        // Step 4: Save transaction history.
        transactionHistoryRepository.save(history);
    }

    private void validateEvent(TransactionSubmittedEvent event) {

        if (event == null) {
            throw new IllegalArgumentException("Event cannot be null");
        }

        if (event.eventId() == null) {
            throw new IllegalArgumentException("Event ID is required");
        }

        if (!EXPECTED_EVENT_TYPE.equals(event.eventType())) {
            throw new IllegalArgumentException("Unsupported event type");
        }

        if (!EXPECTED_AGGREGATE_TYPE.equals(event.aggregateType())) {
            throw new IllegalArgumentException("Unsupported aggregate type");
        }

        if (!Integer.valueOf(SUPPORTED_SCHEMA_VERSION)
                .equals(event.schemaVersion())) {
            throw new IllegalArgumentException("Unsupported schema version");
        }

        if (event.aggregateId() == null || event.createdAt() == null) {
            throw new IllegalArgumentException(
                    "Aggregate ID and event creation time are required"
            );
        }

        if (event.correlationId() == null
                || event.correlationId().isBlank()) {
            throw new IllegalArgumentException(
                    "Correlation ID is required"
            );
        }

        if (event.payload() == null) {
            throw new IllegalArgumentException("Event payload is required");
        }

        if (!event.aggregateId().equals(event.payload().transactionId())) {
            throw new IllegalArgumentException(
                    "Aggregate ID does not match transaction ID"
            );
        }
    }

    private TransactionHistory toTransactionHistory(
            TransactionSubmittedEvent event) {

        TransactionSubmittedPayload payload = event.payload();

        validatePayload(payload);

        BigDecimal amount;

        try {
            amount = new BigDecimal(payload.amount())
                    .setScale(4, RoundingMode.UNNECESSARY);
        } catch (NumberFormatException | ArithmeticException exception) {
            throw new IllegalArgumentException(
                    "Invalid transaction amount",
                    exception
            );
        }

        if (amount.compareTo(BigDecimal.ZERO) <= 0
                || amount.precision() - amount.scale() > 15) {
            throw new IllegalArgumentException(
                    "Transaction amount is outside supported limits"
            );
        }

        return new TransactionHistory(
                payload.transactionId(),
                event.eventId(),
                payload.customerRef(),
                payload.merchantRef(),
                amount,
                payload.currency(),
                parseEnum(TransactionType.class, payload.transactionType()),
                parseEnum(PaymentStatus.class, payload.paymentStatus()),
                parseEnum(PaymentChannel.class, payload.channel()),
                payload.deviceRef(),
                payload.occurredAt(),
                event.createdAt()
        );
    }

    private void validatePayload(TransactionSubmittedPayload payload) {

        if (payload.transactionId() == null
                || payload.customerRef() == null
                || payload.customerRef().isBlank()
                || payload.merchantRef() == null
                || payload.merchantRef().isBlank()
                || payload.amount() == null
                || payload.currency() == null
                || payload.occurredAt() == null) {

            throw new IllegalArgumentException(
                    "Required transaction fields are missing"
            );
        }

        if (payload.customerRef().length() > 64
                || payload.merchantRef().length() > 64) {
            throw new IllegalArgumentException(
                    "Customer or merchant reference is too long"
            );
        }

        if (!payload.currency().matches("[A-Z]{3}")) {
            throw new IllegalArgumentException(
                    "Invalid currency format"
            );
        }

        if (payload.deviceRef() != null
                && payload.deviceRef().length() > 64) {
            throw new IllegalArgumentException(
                    "Device reference is too long"
            );
        }
    }

    private <T extends Enum<T>> T parseEnum(
            Class<T> enumType,
            String value) {

        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(
                    enumType.getSimpleName() + " is required"
            );
        }

        try {
            return Enum.valueOf(enumType, value);
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException(
                    "Unsupported " + enumType.getSimpleName() + ": " + value,
                    exception
            );
        }
    }
}
