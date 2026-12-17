package com.sergiodelrey.retail.inventory.messaging.event;

import java.time.Instant;
import java.util.List;

/**
 * This service's copy of the event published by orders-service. Only the JSON shape is shared,
 * so each service can evolve and be deployed on its own.
 */
public record OrderCreatedEvent(String orderId, String customerId, List<Item> items, Instant createdAt) {

    public record Item(String sku, int quantity) {
    }
}
