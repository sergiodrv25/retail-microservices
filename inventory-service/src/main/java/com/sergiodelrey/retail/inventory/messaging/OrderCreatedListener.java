package com.sergiodelrey.retail.inventory.messaging;

import com.sergiodelrey.retail.inventory.messaging.event.OrderCreatedEvent;
import com.sergiodelrey.retail.inventory.messaging.event.StockResultEvent;
import com.sergiodelrey.retail.inventory.service.StockReservationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
public class OrderCreatedListener {

    private static final Logger log = LoggerFactory.getLogger(OrderCreatedListener.class);

    private final StockReservationService reservationService;
    private final KafkaTemplate<String, Object> kafkaTemplate;

    public OrderCreatedListener(StockReservationService reservationService, KafkaTemplate<String, Object> kafkaTemplate) {
        this.reservationService = reservationService;
        this.kafkaTemplate = kafkaTemplate;
    }

    @KafkaListener(topics = KafkaTopics.ORDERS_CREATED)
    public void onOrderCreated(OrderCreatedEvent event) {
        try (MDC.MDCCloseable ignored = MDC.putCloseable("orderId", event.orderId())) {
            log.info("OrderCreatedEvent received with {} items", event.items().size());
            StockResultEvent result = reservationService.reserve(event);
            // join(): wait for Kafka to confirm the send. If it fails, the listener throws, the error
            // handler retries, and the idempotent reservation simply republishes the same result.
            kafkaTemplate.send(KafkaTopics.STOCK_RESULTS, result.orderId(), result).join();
            log.info("StockResultEvent {} published", result.status());
        }
    }
}
