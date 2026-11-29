package com.payshield.risk.Event.Consumer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import com.payshield.risk.DTO.Event.TransactionSubmittedEvent;
import com.payshield.risk.Services.TransactionIngestionService;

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

        TransactionSubmittedEvent event =
                objectMapper.readValue(
                        message,
                        TransactionSubmittedEvent.class
                );

        log.info(
                "Received transaction event. eventId={}, transactionId={}",
                event.eventId(),
                event.payload() == null
                        ? null
                        : event.payload().transactionId()
        );

        ingestionService.process(event);
    }
}