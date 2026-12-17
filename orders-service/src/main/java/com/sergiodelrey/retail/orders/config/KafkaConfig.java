package com.sergiodelrey.retail.orders.config;

import com.sergiodelrey.retail.orders.domain.OrderNotFoundException;
import com.sergiodelrey.retail.orders.messaging.KafkaTopics;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.common.TopicPartition;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaOperations;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;

@Configuration
public class KafkaConfig {

    private static final int PARTITIONS = 3;

    @Bean
    NewTopic ordersCreatedTopic() {
        return TopicBuilder.name(KafkaTopics.ORDERS_CREATED).partitions(PARTITIONS).replicas(1).build();
    }

    @Bean
    NewTopic stockResultsTopic() {
        return TopicBuilder.name(KafkaTopics.STOCK_RESULTS).partitions(PARTITIONS).replicas(1).build();
    }

    @Bean
    NewTopic stockResultsDeadLetterTopic() {
        return TopicBuilder.name(KafkaTopics.STOCK_RESULTS + KafkaTopics.DLT_SUFFIX)
                .partitions(PARTITIONS).replicas(1).build();
    }

    /**
     * Retries a failed message twice, one second apart. If it still fails it is sent to the
     * dead letter topic instead of blocking the partition, so it can be inspected and replayed.
     */
    @Bean
    DefaultErrorHandler kafkaErrorHandler(KafkaOperations<?, ?> kafkaOperations) {
        DeadLetterPublishingRecoverer recoverer = new DeadLetterPublishingRecoverer(kafkaOperations,
                (record, ex) -> new TopicPartition(record.topic() + KafkaTopics.DLT_SUFFIX, record.partition()));
        DefaultErrorHandler errorHandler = new DefaultErrorHandler(recoverer, new FixedBackOff(1000L, 2L));
        // Retrying will not make a missing order appear: send it straight to the DLT
        errorHandler.addNotRetryableExceptions(OrderNotFoundException.class);
        return errorHandler;
    }
}
