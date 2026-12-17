package com.sergiodelrey.retail.inventory.domain;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

/**
 * Result of processing one order. Its id is the order id, so the same order is never reserved
 * twice even if Kafka delivers the event more than once (at-least-once delivery).
 */
@Document(collection = "reservations")
public record Reservation(@Id String orderId, Status status, String reason, Instant processedAt) {

    public enum Status {
        RESERVED,
        REJECTED
    }

    public static Reservation reserved(String orderId) {
        return new Reservation(orderId, Status.RESERVED, null, Instant.now());
    }

    public static Reservation rejected(String orderId, String reason) {
        return new Reservation(orderId, Status.REJECTED, reason, Instant.now());
    }
}
