package com.payshield.investigation.Config;


import java.time.Duration;

import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.TopicPartition;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.CommonErrorHandler;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.listener.RetryListener;
import org.springframework.kafka.support.ExponentialBackOffWithMaxRetries;

import com.payshield.investigation.Exceptions.event.InvalidRiskEvaluatedEventException;

import tools.jackson.core.JacksonException;

@Configuration
public class KafkaConfig {

    private static final Logger log =
            LoggerFactory.getLogger(KafkaConfig.class);

    @Bean
    public NewTopic riskEvaluatedTopic(
            @Value("${payshield.kafka.topics.risk-evaluated}")
            String topic,
            @Value("${payshield.kafka.partitions}")
            int partitions,
            @Value("${payshield.kafka.dlt-replication-factor}")
            short replicationFactor) {

        return TopicBuilder.name(topic)
                .partitions(partitions)
                .replicas(replicationFactor)
                .build();
    }

    @Bean
    public NewTopic riskEvaluatedDltTopic(
            @Value("${payshield.kafka.topics.risk-evaluated-dlt}")
            String topic,
            @Value("${payshield.kafka.partitions}")
            int partitions,
            @Value("${payshield.kafka.dlt-replication-factor}")
            short replicationFactor) {

        return TopicBuilder.name(topic)
                .partitions(partitions)
                .replicas(replicationFactor)
                .build();
    }

    @Bean
    public NewTopic alertCreatedTopic(
            @Value("${payshield.kafka.topics.alert-created}")
            String topic,
            @Value("${payshield.kafka.partitions}")
            int partitions,
            @Value("${payshield.kafka.dlt-replication-factor}")
            short replicationFactor) {

        return TopicBuilder.name(topic)
                .partitions(partitions)
                .replicas(replicationFactor)
                .build();
    }

    @Bean
    public NewTopic investigationUpdatedTopic(
            @Value("${payshield.kafka.topics.investigation-updated}")
            String topic,
            @Value("${payshield.kafka.partitions}")
            int partitions,
            @Value("${payshield.kafka.dlt-replication-factor}")
            short replicationFactor) {

        return TopicBuilder.name(topic)
                .partitions(partitions)
                .replicas(replicationFactor)
                .build();
    }

    @Bean
    public DeadLetterPublishingRecoverer deadLetterPublishingRecoverer(
            KafkaTemplate<String, String> kafkaTemplate,
            @Value("${payshield.kafka.topics.risk-evaluated-dlt}")
            String dltTopic) {

        DeadLetterPublishingRecoverer recoverer =
                new DeadLetterPublishingRecoverer(
                        kafkaTemplate,
                        (record, exception) ->
                                new TopicPartition(
                                        dltTopic,
                                        record.partition()
                                )
                );

        recoverer.setFailIfSendResultIsError(true);

        recoverer.setWaitForSendResultTimeout(
                Duration.ofSeconds(15)
        );

        return recoverer;
    }

    @Bean
    public CommonErrorHandler kafkaErrorHandler(
            DeadLetterPublishingRecoverer recoverer,

            @Value("${payshield.kafka.retry.max-attempts}")
            int maxAttempts,

            @Value("${payshield.kafka.retry.initial-backoff}")
            Duration initialBackoff,

            @Value("${payshield.kafka.retry.multiplier}")
            double multiplier,

            @Value("${payshield.kafka.retry.max-backoff}")
            Duration maxBackoff) {

        if (maxAttempts < 1) {
            throw new IllegalArgumentException(
                    "max-attempts must be at least 1"
            );
        }

        ExponentialBackOffWithMaxRetries backOff =
                new ExponentialBackOffWithMaxRetries(maxAttempts - 1);

        backOff.setInitialInterval(initialBackoff.toMillis());
        backOff.setMultiplier(multiplier);
        backOff.setMaxInterval(maxBackoff.toMillis());

        DefaultErrorHandler errorHandler =
                new DefaultErrorHandler(recoverer, backOff);

        // Invalid data must not be retried.
        errorHandler.addNotRetryableExceptions(
                InvalidRiskEvaluatedEventException.class,
                JacksonException.class
        );

        errorHandler.setRetryListeners(new RetryListener() {

            @Override
            public void failedDelivery(
                    ConsumerRecord<?, ?> record,
                    Exception exception,
                    int deliveryAttempt) {

                log.warn(
                        "Kafka delivery failed. topic={}, partition={}, offset={}, attempt={}, error={}",
                        record.topic(),
                        record.partition(),
                        record.offset(),
                        deliveryAttempt,
                        exception.getMessage()
                );
            }

            @Override
            public void recovered(
                    ConsumerRecord<?, ?> record,
                    Exception exception) {

                log.error(
                        "Kafka record recovered to DLT. topic={}, partition={}, offset={}, error={}",
                        record.topic(),
                        record.partition(),
                        record.offset(),
                        exception.getMessage()
                );
            }

            @Override
            public void recoveryFailed(
                    ConsumerRecord<?, ?> record,
                    Exception original,
                    Exception recoveryFailure) {

                log.error(
                        "Kafka DLT recovery failed. topic={}, partition={}, offset={}",
                        record.topic(),
                        record.partition(),
                        record.offset(),
                        recoveryFailure
                );
            }
        });

        return errorHandler;
    }
}
