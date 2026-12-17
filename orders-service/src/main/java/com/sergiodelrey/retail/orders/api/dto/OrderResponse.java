package com.sergiodelrey.retail.orders.api.dto;

import com.sergiodelrey.retail.orders.domain.Order;
import com.sergiodelrey.retail.orders.domain.OrderLine;
import com.sergiodelrey.retail.orders.domain.OrderStatus;

import java.time.Instant;
import java.util.List;

public record OrderResponse(
        String id,
        String customerId,
        List<OrderLine> lines,
        OrderStatus status,
        String rejectionReason,
        Instant createdAt,
        Instant updatedAt) {

    public static OrderResponse from(Order order) {
        return new OrderResponse(order.getId(), order.getCustomerId(), order.getLines(), order.getStatus(),
                order.getRejectionReason(), order.getCreatedAt(), order.getUpdatedAt());
    }
}
