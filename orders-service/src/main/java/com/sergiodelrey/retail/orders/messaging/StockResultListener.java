package com.sergiodelrey.retail.orders.messaging;

import com.sergiodelrey.retail.orders.messaging.event.StockResultEvent;
import com.sergiodelrey.retail.orders.service.OrderService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class StockResultListener {

    private static final Logger log = LoggerFactory.getLogger(StockResultListener.class);

    private final OrderService orderService;

    public StockResultListener(OrderService orderService) {
        this.orderService = orderService;
    }

    @KafkaListener(topics = KafkaTopics.STOCK_RESULTS)
    public void onStockResult(StockResultEvent event) {
        // orderId goes into every log line of this message, so Kibana can follow an order end to end
        try (MDC.MDCCloseable ignored = MDC.putCloseable("orderId", event.orderId())) {
            log.info("Stock result received: {}", event.status());
            orderService.applyStockResult(event);
        }
    }
}
