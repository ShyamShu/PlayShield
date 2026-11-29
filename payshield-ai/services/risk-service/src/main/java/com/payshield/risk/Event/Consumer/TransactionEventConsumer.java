package com.payshield.risk.Event.Consumer;

import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import com.payshield.risk.DTO.Event.TransactionSubmittedEvent;
import com.payshield.risk.Services.TransactionIngestionService;
import com.payshield.risk.Exceptions.event.InvalidTransactionEventException;

@Component
public class TransactionEventConsumer {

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

        TransactionSubmittedEvent event;

        try {
            event = objectMapper.readValue(
                    message,
                    TransactionSubmittedEvent.class
            );
        } catch (JsonProcessingException ex) {

            throw new InvalidTransactionEventException(
                    "Unable to deserialize transaction submitted event",
                    ex
            );
        }

        if (event == null) {
            throw new InvalidTransactionEventException(
                    "Transaction event cannot be null"
            );
        }

        ingestionService.process(event);
    }
}