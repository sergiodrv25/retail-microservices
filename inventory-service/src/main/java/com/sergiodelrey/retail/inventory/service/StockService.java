package com.sergiodelrey.retail.inventory.service;

import com.sergiodelrey.retail.inventory.domain.StockItem;
import com.sergiodelrey.retail.inventory.domain.StockItemNotFoundException;
import com.sergiodelrey.retail.inventory.domain.StockItemRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class StockService {

    private final StockItemRepository repository;

    public StockService(StockItemRepository repository) {
        this.repository = repository;
    }

    public List<StockItem> findAll() {
        return repository.findAll(Sort.by("sku"));
    }

    public StockItem findBySku(String sku) {
        return repository.findById(sku).orElseThrow(() -> new StockItemNotFoundException(sku));
    }

    /** Creates the SKU if it does not exist, or overwrites its name and available units. */
    public StockItem upsert(String sku, String name, int available) {
        StockItem item = repository.findById(sku)
                .map(existing -> {
                    existing.update(name, available);
                    return existing;
                })
                .orElseGet(() -> new StockItem(sku, name, available));
        return repository.save(item);
    }
}
