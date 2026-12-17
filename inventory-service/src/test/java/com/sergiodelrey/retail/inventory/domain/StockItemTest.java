package com.sergiodelrey.retail.inventory.domain;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class StockItemTest {

    @Test
    void reservingDecreasesAvailableUnits() {
        StockItem item = new StockItem("SKU-001", "Camiseta basica", 5);

        item.reserve(2);

        assertThat(item.getAvailable()).isEqualTo(3);
    }

    @Test
    void stockCanNeverGoNegative() {
        StockItem item = new StockItem("SKU-001", "Camiseta basica", 1);

        assertThatThrownBy(() -> item.reserve(2)).isInstanceOf(IllegalStateException.class);
        assertThat(item.getAvailable()).isEqualTo(1);
    }

    @Test
    void zeroOrNegativeQuantitiesCannotBeReserved() {
        StockItem item = new StockItem("SKU-001", "Camiseta basica", 5);

        assertThat(item.canReserve(0)).isFalse();
        assertThat(item.canReserve(-1)).isFalse();
    }
}
