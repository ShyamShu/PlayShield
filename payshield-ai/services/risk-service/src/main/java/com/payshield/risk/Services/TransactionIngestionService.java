
package com.payshield.risk.Services;

import java.math.BigDecimal;
import java.math.RoundingMode;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.payshield.risk.DTO.Event.TransactionSubmittedEvent;
import com.payshield.risk.DTO.Event.TransactionSubmittedPayload;
import com.payshield.risk.Entity.RiskResult;
import com.payshield.risk.Entity.TransactionHistory;
import com.payshield.risk.Enums.PaymentChannel;
import com.payshield.risk.Enums.PaymentStatus;
import com.payshield.risk.Enums.TransactionType;
import com.payshield.risk.Exceptions.event.InvalidTransactionEventException;
import com.payshield.risk.Repository.ProcessedEventRepository;
import com.payshield.risk.Repository.TransactionHistoryRepository;

@Service
public class TransactionIngestionService {

    private static final Logger log =
            LoggerFactory.getLogger(TransactionIngestionService.class);

    private static final String SOURCE_TOPIC = "transaction-submitted";

    private static final String EXPECTED_EVENT_TYPE =
            "TRANSACTION_SUBMITTED";

    private static final String EXPECTED_AGGREGATE_TYPE =
            "TRANSACTION";

    private static final int SUPPORTED_SCHEMA_VERSION = 1;

    private final ProcessedEventRepository processedEventRepository;
    private final TransactionHistoryRepository transactionHistoryRepository;
    private final RiskScoringService riskScoringService;

    public TransactionIngestionService(
            ProcessedEventRepository processedEventRepository,
            TransactionHistoryRepository transactionHistoryRepository,
            RiskScoringService riskScoringService) {

        this.processedEventRepository = processedEventRepository;
        this.transactionHistoryRepository = transactionHistoryRepository;
        this.riskScoringService = riskScoringService;
    }

    @Transactional
    public void process(TransactionSubmittedEvent event) {

        // Step 1: Validate incoming event.
        validateEvent(event);

        // Step 2: Atomically claim this event ID.
        int inserted = processedEventRepository.insertIfAbsent(
                event.eventId(),
                SOURCE_TOPIC
        );

        // Step 3: Ignore duplicate events.
        if (inserted == 0) {
            log.info(
                    "Duplicate event ignored. eventId={}",
                    event.eventId()
            );
            return;
        }

        // Step 4: Convert event payload into TransactionHistory.
        TransactionHistory history = toTransactionHistory(event);

        // Step 5: Persist transaction history.
        // Flush ensures the current transaction is visible
        // to the VELOCITY historical count query.
        history = transactionHistoryRepository.saveAndFlush(history);

        log.info(
                "Transaction history saved. transactionId={}, customerRef={}",
                history.getTransactionId(),
                history.getCustomerRef()
        );

        // Step 6: Execute risk scoring.
        try {

            log.info(
                    "Calling risk scoring. transactionId={}",
                    history.getTransactionId()
            );

            RiskResult result = riskScoringService.evaluate(
                    history,
                    event.eventId(),
                    event.correlationId()
            );

            log.info(
                    "Risk scoring completed. transactionId={}, score={}, category={}",
                    result.getTransactionId(),
                    result.getScore(),
                    result.getCategory()
            );

        } catch (RuntimeException exception) {

            log.error(
                    "Risk scoring failed. transactionId={}, eventId={}",
                    history.getTransactionId(),
                    event.eventId(),
                    exception
            );

            throw exception;
        }
    }

    private void validateEvent(TransactionSubmittedEvent event) {

        if (event == null) {
            throw new InvalidTransactionEventException(
                    "Event cannot be null"
            );
        }

        if (event.eventId() == null) {
            throw new InvalidTransactionEventException(
                    "Event ID is required"
            );
        }

        if (!EXPECTED_EVENT_TYPE.equals(event.eventType())) {
            throw new InvalidTransactionEventException(
                    "Unsupported event type"
            );
        }

        if (!EXPECTED_AGGREGATE_TYPE.equals(event.aggregateType())) {
            throw new InvalidTransactionEventException(
                    "Unsupported aggregate type"
            );
        }

        if (!Integer.valueOf(SUPPORTED_SCHEMA_VERSION)
                .equals(event.schemaVersion())) {
            throw new InvalidTransactionEventException(
                    "Unsupported schema version"
            );
        }

        if (event.aggregateId() == null || event.createdAt() == null) {
            throw new InvalidTransactionEventException(
                    "Aggregate ID and event creation time are required"
            );
        }

        if (event.correlationId() == null
                || event.correlationId().isBlank()) {
            throw new InvalidTransactionEventException(
                    "Correlation ID is required"
            );
        }

        if (event.payload() == null) {
            throw new InvalidTransactionEventException(
                    "Event payload is required"
            );
        }

        if (!event.aggregateId().equals(
                event.payload().transactionId())) {
            throw new InvalidTransactionEventException(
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

            throw new InvalidTransactionEventException(
                    "Invalid transaction amount",
                    exception
            );
        }

        if (amount.compareTo(BigDecimal.ZERO) <= 0
                || amount.precision() - amount.scale() > 15) {

            throw new InvalidTransactionEventException(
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
                event.createdAt(),
                event.correlationId() // Add this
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

            throw new InvalidTransactionEventException(
                    "Required transaction fields are missing"
            );
        }

        if (payload.customerRef().length() > 64
                || payload.merchantRef().length() > 64) {

            throw new InvalidTransactionEventException(
                    "Customer or merchant reference is too long"
            );
        }

        if (!payload.currency().matches("[A-Z]{3}")) {
            throw new InvalidTransactionEventException(
                    "Invalid currency format"
            );
        }

        if (payload.deviceRef() != null
                && payload.deviceRef().length() > 64) {

            throw new InvalidTransactionEventException(
                    "Device reference is too long"
            );
        }
    }

    private <T extends Enum<T>> T parseEnum(
            Class<T> enumType,
            String value) {

        if (value == null || value.isBlank()) {
            throw new InvalidTransactionEventException(
                    enumType.getSimpleName() + " is required"
            );
        }

        try {
            return Enum.valueOf(enumType, value);

        } catch (IllegalArgumentException exception) {

            throw new InvalidTransactionEventException(
                    "Unsupported " + enumType.getSimpleName() + ": " + value,
                    exception
            );
        }
    }
}
