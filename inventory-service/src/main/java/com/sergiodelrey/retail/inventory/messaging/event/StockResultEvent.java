package com.sergiodelrey.retail.inventory.messaging.event;

import com.sergiodelrey.retail.inventory.domain.Reservation;

public record StockResultEvent(String orderId, Status status, String reason) {

    public enum Status {
        RESERVED,
        REJECTED
    }

    public static StockResultEvent from(Reservation reservation) {
        Status status = reservation.status() == Reservation.Status.RESERVED ? Status.RESERVED : Status.REJECTED;
        return new StockResultEvent(reservation.orderId(), status, reservation.reason());
    }
}
