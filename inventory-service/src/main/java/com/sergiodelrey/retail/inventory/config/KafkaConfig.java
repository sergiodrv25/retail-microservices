package com.sergiodelrey.retail.inventory.config;

import com.sergiodelrey.retail.inventory.messaging.KafkaTopics;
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
    NewTopic ordersCreatedDeadLetterTopic() {
        return TopicBuilder.name(KafkaTopics.ORDERS_CREATED + KafkaTopics.DLT_SUFFIX)
                .partitions(PARTITIONS).replicas(1).build();
    }

    /**
     * Retries a failed message three times, one second apart (this also covers optimistic locking
     * conflicts). If it still fails it goes to the dead letter topic instead of blocking the partition.
     */
    @Bean
    DefaultErrorHandler kafkaErrorHandler(KafkaOperations<?, ?> kafkaOperations) {
        DeadLetterPublishingRecoverer recoverer = new DeadLetterPublishingRecoverer(kafkaOperations,
                (record, ex) -> new TopicPartition(record.topic() + KafkaTopics.DLT_SUFFIX, record.partition()));
        return new DefaultErrorHandler(recoverer, new FixedBackOff(1000L, 3L));
    }
}
