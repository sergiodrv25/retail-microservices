package com.sergiodelrey.retail.orders.domain;

public enum OrderStatus {
    /** Created, waiting for the inventory service to reserve stock. */
    PENDING,
    /** Stock reserved: the order can be fulfilled. */
    CONFIRMED,
    /** Stock could not be reserved. */
    REJECTED
}
