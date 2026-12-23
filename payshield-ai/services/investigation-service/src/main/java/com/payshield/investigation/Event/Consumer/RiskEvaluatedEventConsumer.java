package com.payshield.investigation.Event.Consumer;


import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import com.payshield.investigation.Services.RiskEvaluatedIngestionService;

@Component
public class RiskEvaluatedEventConsumer {

    private final RiskEvaluatedIngestionService ingestionService;

    public RiskEvaluatedEventConsumer(
            RiskEvaluatedIngestionService ingestionService) {

        this.ingestionService = ingestionService;
    }

    @KafkaListener(
            topics = "${payshield.kafka.topics.risk-evaluated}",
            groupId = "${spring.kafka.consumer.group-id}"
    )
    public void consume(String message) {

        // No database operations here.
        // Let processing exceptions propagate to Kafka's error handler.
        ingestionService.process(message);
    }
}
