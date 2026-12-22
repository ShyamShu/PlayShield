
package com.payshield.risk.Event.Consumer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import com.payshield.risk.DTO.Event.TransactionSubmittedEvent;
import com.payshield.risk.Exceptions.event.InvalidTransactionEventException;
import com.payshield.risk.Services.TransactionIngestionService;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

@Component
public class TransactionEventConsumer {

    private static final Logger log =
            LoggerFactory.getLogger(TransactionEventConsumer.class);

    private final ObjectMapper objectMapper;
    private final TransactionIngestionService ingestionService;

    public TransactionEventConsumer(
            ObjectMapper objectMapper,
            TransactionIngestionService ingestionService) {

        this.objectMapper = objectMapper;
        this.ingestionService = ingestionService;
    }

    
@KafkaListener(
        topics = "${payshield.kafka.topics.transaction-submitted}",
        groupId = "${spring.kafka.consumer.group-id}"
)
public void consume(String message) {

    final TransactionSubmittedEvent event;

    try {
        event = objectMapper.readValue(
                message,
                TransactionSubmittedEvent.class
        );
    } catch (JacksonException exception) {

        log.error(
                "Invalid transaction event JSON. Message cannot be deserialized."
        );

        throw new InvalidTransactionEventException(
                "Invalid transaction event JSON",
                exception
        );
    }

    String correlationId = event.correlationId();

    if (correlationId == null || correlationId.isBlank()) {
        correlationId = "missing-" + event.eventId();
    }

    try {
        MDC.put("correlationId", correlationId);

        log.info(
                "Received transaction event. eventId={}, transactionId={}, correlationId={}",
                event.eventId(),
                event.payload() == null
                        ? null
                        : event.payload().transactionId(),
                correlationId
        );

        // Do not catch processing exceptions.
        // They must propagate to Spring Kafka's error handler.
        ingestionService.process(event);

    } finally {
        MDC.remove("correlationId");
    }
}

}
