package com.sergiodelrey.retail.orders.messaging.event;

/**
 * Result of the stock reservation, published by inventory-service.
 */
public record StockResultEvent(String orderId, Status status, String reason) {

    public enum Status {
        RESERVED,
        REJECTED
    }
}
