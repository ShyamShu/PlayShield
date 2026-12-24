package com.payshield.investigation.Config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "payshield.kafka.topics")
public record KafkaTopicProperties(
        String riskEvaluated,
        String riskEvaluatedDlt,
        String alertCreated,
        String investigationUpdated
) {}