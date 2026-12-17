package com.sergiodelrey.retail.orders.domain;

import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Version;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.List;

@Document(collection = "orders")
public class Order {

    @Id
    private String id;
    private String customerId;
    private List<OrderLine> lines;
    private OrderStatus status;
    private String rejectionReason;
    private Instant createdAt;
    private Instant updatedAt;

    /** Optimistic locking: two concurrent updates of the same order cannot overwrite each other. */
    @Version
    private Long version;

    protected Order() {
        // used by Spring Data
    }

    public static Order create(String customerId, List<OrderLine> lines) {
        Order order = new Order();
        order.customerId = customerId;
        order.lines = List.copyOf(lines);
        order.status = OrderStatus.PENDING;
        order.createdAt = Instant.now();
        order.updatedAt = order.createdAt;
        return order;
    }

    public void confirm() {
        if (status != OrderStatus.PENDING) {
            return; // already resolved: applying the same result twice changes nothing
        }
        status = OrderStatus.CONFIRMED;
        updatedAt = Instant.now();
    }

    public void reject(String reason) {
        if (status != OrderStatus.PENDING) {
            return;
        }
        status = OrderStatus.REJECTED;
        rejectionReason = reason;
        updatedAt = Instant.now();
    }

    public String getId() {
        return id;
    }

    public String getCustomerId() {
        return customerId;
    }

    public List<OrderLine> getLines() {
        return lines;
    }

    public OrderStatus getStatus() {
        return status;
    }

    public String getRejectionReason() {
        return rejectionReason;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
