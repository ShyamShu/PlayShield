package com.payshield.investigation.Services;

import java.util.List;
import java.util.concurrent.TimeUnit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import com.payshield.investigation.Entity.OutboxEvent;

@Service
public class OutboxPublisherService {

    private static final Logger log
            = LoggerFactory.getLogger(OutboxPublisherService.class);

    private final OutboxClaimService claimService;
    private final OutboxDeliveryStateService deliveryStateService;
    private final RetryBackoffService retryBackoffService;
    private final KafkaTemplate<String, String> kafkaTemplate;

    private final int batchSize;

    public OutboxPublisherService(
            OutboxClaimService claimService,
            OutboxDeliveryStateService deliveryStateService,
            RetryBackoffService retryBackoffService,
            KafkaTemplate<String, String> kafkaTemplate,
            @Value("${payshield.investigation.outbox.batch-size:50}") int batchSize
    ) {
        this.claimService = claimService;
        this.deliveryStateService = deliveryStateService;
        this.retryBackoffService = retryBackoffService;
        this.kafkaTemplate = kafkaTemplate;
        this.batchSize = batchSize;
    }

    @Scheduled(
            fixedDelayString
            = "${payshield.investigation.outbox.poll-interval:1s}"
    )
    public void publishPendingEvents() {

        List<OutboxEvent> events
                = claimService.claimBatch(batchSize);

        if (events.isEmpty()) {
            return;
        }

        log.info(
                "Claimed {} investigation outbox events for publishing",
                events.size()
        );

        for (OutboxEvent event : events) {
            publishEvent(event);
        }
    }

    private void publishEvent(OutboxEvent event) {

        try {
            // Set correlation ID for all logs generated while processing this event.
            if (event.getCorrelationId() != null) {
                MDC.put("correlationId", event.getCorrelationId());
            } else {
                MDC.remove("correlationId");
            }

            String json = event.getPayload().toString();

            kafkaTemplate.send(
                    event.getTopic(),
                    event.getPartitionKey(),
                    json
            ).get(30, TimeUnit.SECONDS);

            boolean published
                    = deliveryStateService.markPublished(
                            event.getId(),
                            event.getClaimToken()
                    );

            if (!published) {

                log.warn(
                        "Kafka acknowledged event but claim was lost. eventId={}, topic={}",
                        event.getId(),
                        event.getTopic()
                );

            } else {

                log.info(
                        "Investigation event published successfully. eventId={}, eventType={}, topic={}, aggregateId={}",
                        event.getId(),
                        event.getEventType(),
                        event.getTopic(),
                        event.getAggregateId()
                );
            }

        } catch (Exception exception) {

            try {

                var nextAttempt
                        = retryBackoffService.calculateNextAttempt(
                                event.getAttempts()
                        );

                boolean recorded
                        = deliveryStateService.recordFailure(
                                event.getId(),
                                event.getClaimToken(),
                                nextAttempt,
                                exception.getMessage() == null
                                ? exception.getClass().getSimpleName()
                                : exception.getMessage()
                        );

                if (recorded) {

                    log.error(
                            "Investigation event publication failed. eventId={}, topic={}, attempts={}, nextAttempt={}",
                            event.getId(),
                            event.getTopic(),
                            event.getAttempts() + 1,
                            nextAttempt,
                            exception
                    );

                } else {

                    log.warn(
                            "Could not record publication failure because claim was lost. eventId={}",
                            event.getId()
                    );
                }

            } catch (Exception stateException) {

                log.error(
                        "Could not update outbox failure state. eventId={}",
                        event.getId(),
                        stateException
                );
            }

        } finally {
            // Important: publisher thread is reused for subsequent events.
            MDC.remove("correlationId");
        }
    }
}
