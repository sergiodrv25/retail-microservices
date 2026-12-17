package com.sergiodelrey.retail.orders.messaging.event;

import com.sergiodelrey.retail.orders.domain.Order;

import java.time.Instant;
import java.util.List;

/**
 * Event contract shared with inventory-service through Kafka (JSON).
 * Each service keeps its own copy of the contract so they can be deployed independently.
 */
public record OrderCreatedEvent(String orderId, String customerId, List<Item> items, Instant createdAt) {

    public record Item(String sku, int quantity) {
    }

    public static OrderCreatedEvent from(Order order) {
        List<Item> items = order.getLines().stream()
                .map(line -> new Item(line.sku(), line.quantity()))
                .toList();
        return new OrderCreatedEvent(order.getId(), order.getCustomerId(), items, order.getCreatedAt());
    }
}
