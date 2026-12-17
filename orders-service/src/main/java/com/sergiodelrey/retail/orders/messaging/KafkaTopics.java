package com.sergiodelrey.retail.orders.messaging;

public final class KafkaTopics {

    /** Published by orders-service when a new order is created. */
    public static final String ORDERS_CREATED = "orders.created";

    /** Published by inventory-service with the result of the stock reservation. */
    public static final String STOCK_RESULTS = "stock.results";

    /** Dead letter suffix: messages that still fail after the retries end up here. */
    public static final String DLT_SUFFIX = ".DLT";

    private KafkaTopics() {
    }
}
