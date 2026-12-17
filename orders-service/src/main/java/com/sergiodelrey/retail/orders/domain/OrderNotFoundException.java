package com.sergiodelrey.retail.orders.domain;

public class OrderNotFoundException extends RuntimeException {

    public OrderNotFoundException(String orderId) {
        super("Order " + orderId + " does not exist");
    }
}
