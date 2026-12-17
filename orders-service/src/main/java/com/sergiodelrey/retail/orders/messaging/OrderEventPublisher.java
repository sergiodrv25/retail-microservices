package com.sergiodelrey.retail.orders.messaging;

import com.sergiodelrey.retail.orders.domain.Order;
import com.sergiodelrey.retail.orders.messaging.event.OrderCreatedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
public class OrderEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(OrderEventPublisher.class);

    private final KafkaTemplate<String, Object> kafkaTemplate;

    public OrderEventPublisher(KafkaTemplate<String, Object> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    public void publishOrderCreated(Order order) {
        OrderCreatedEvent event = OrderCreatedEvent.from(order);
        // The order id is the message key: every event of the same order goes to the same
        // partition, so they are consumed in order.
        kafkaTemplate.send(KafkaTopics.ORDERS_CREATED, order.getId(), event)
                .whenComplete((result, ex) -> {
                    if (ex != null) {
                        log.error("Could not publish OrderCreatedEvent for order {}", order.getId(), ex);
                    } else {
                        log.info("OrderCreatedEvent published to {} partition {} offset {}",
                                result.getRecordMetadata().topic(),
                                result.getRecordMetadata().partition(),
                                result.getRecordMetadata().offset());
                    }
                });
    }
}
