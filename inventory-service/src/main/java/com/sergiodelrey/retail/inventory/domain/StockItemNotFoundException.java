package com.sergiodelrey.retail.inventory.domain;

public class StockItemNotFoundException extends RuntimeException {

    public StockItemNotFoundException(String sku) {
        super("SKU " + sku + " does not exist");
    }
}
