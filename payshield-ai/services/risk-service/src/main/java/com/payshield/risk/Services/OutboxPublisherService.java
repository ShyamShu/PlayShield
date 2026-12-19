
package com.payshield.risk.Services;

import java.util.List;
import java.util.concurrent.TimeUnit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import com.payshield.risk.Entity.OutboxEvent;

@Service
public class OutboxPublisherService {

    private static final Logger log =
            LoggerFactory.getLogger(OutboxPublisherService.class);

    private static final String TOPIC = "risk-evaluated";

    private final OutboxClaimService claimService;
    private final OutboxDeliveryStateService deliveryStateService;
    private final RetryBackoffService retryBackoffService;
    private final KafkaTemplate<String, String> kafkaTemplate;

    public OutboxPublisherService(
            OutboxClaimService claimService,
            OutboxDeliveryStateService deliveryStateService,
            RetryBackoffService retryBackoffService,
            KafkaTemplate<String, String> kafkaTemplate
    ) {
        this.claimService = claimService;
        this.deliveryStateService = deliveryStateService;
        this.retryBackoffService = retryBackoffService;
        this.kafkaTemplate = kafkaTemplate;
    }

    @Scheduled(fixedDelay = 5000)
    public void publishPendingEvents() {

        List<OutboxEvent> events = claimService.claimBatch(50);

        if (events.isEmpty()) {
            return;
        }

        log.info("Claimed {} outbox events for publishing", events.size());

        for (OutboxEvent event : events) {
            publishEvent(event);
        }
    }

    private void publishEvent(OutboxEvent event) {

        try {

            String json = event.getPayload().toString();

            kafkaTemplate.send(
                    TOPIC,
                    event.getPartitionKey(),
                    json
            ).get(30, TimeUnit.SECONDS);

            boolean published = deliveryStateService.markPublished(
                    event.getId(),
                    event.getClaimToken()
            );

            if (!published) {
                log.warn(
                        "Kafka acknowledged event but claim was lost. eventId={}",
                        event.getId()
                );
            } else {
                log.info(
                        "Risk event published successfully. eventId={}, aggregateId={}",
                        event.getId(),
                        event.getAggregateId()
                );
            }

        } catch (Exception exception) {

            try {

                var nextAttempt = retryBackoffService
                        .calculateNextAttempt(event.getAttempts());

                boolean recorded = deliveryStateService.recordFailure(
                        event.getId(),
                        event.getClaimToken(),
                        nextAttempt,
                        exception.getMessage() == null
                                ? exception.getClass().getSimpleName()
                                : exception.getMessage()
                );

                if (recorded) {
                    log.error(
                            "Risk event publication failed. eventId={}, attempts={}, nextAttempt={}",
                            event.getId(),
                            event.getAttempts() + 1,
                            nextAttempt,
                            exception
                    );
                } else {
                    log.warn(
                            "Could not record failure because claim was lost. eventId={}",
                            event.getId()
                    );
                }

            } catch (Exception stateException) {
                log.error(
                        "Could not update failure state. eventId={}",
                        event.getId(),
                        stateException
                );
            }
        }
    }
}
