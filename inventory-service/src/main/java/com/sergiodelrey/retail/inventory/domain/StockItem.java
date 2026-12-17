package com.sergiodelrey.retail.inventory.domain;

import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Version;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "stock")
public class StockItem {

    @Id
    private String sku;
    private String name;
    private int available;

    /**
     * Optimistic locking: if two orders try to reserve the same SKU at the same time, the second
     * save fails with OptimisticLockingFailureException and the Kafka error handler retries it
     * against fresh data, so stock can never go negative.
     */
    @Version
    private Long version;

    protected StockItem() {
        // used by Spring Data
    }

    public StockItem(String sku, String name, int available) {
        this.sku = sku;
        this.name = name;
        this.available = available;
    }

    public boolean canReserve(int quantity) {
        return quantity > 0 && available >= quantity;
    }

    public void reserve(int quantity) {
        if (!canReserve(quantity)) {
            throw new IllegalStateException("Cannot reserve " + quantity + " units of " + sku
                    + ", only " + available + " available");
        }
        available -= quantity;
    }

    public void update(String name, int available) {
        this.name = name;
        this.available = available;
    }

    public String getSku() {
        return sku;
    }

    public String getName() {
        return name;
    }

    public int getAvailable() {
        return available;
    }
}
