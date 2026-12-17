package com.sergiodelrey.retail.inventory.config;

import com.sergiodelrey.retail.inventory.domain.StockItem;
import com.sergiodelrey.retail.inventory.domain.StockItemRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.List;

/** Loads a few products the first time the service starts, so the demo works out of the box. */
@Component
@ConditionalOnProperty(name = "inventory.demo-data", havingValue = "true", matchIfMissing = true)
public class DemoDataLoader implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoDataLoader.class);

    private final StockItemRepository repository;

    public DemoDataLoader(StockItemRepository repository) {
        this.repository = repository;
    }

    @Override
    public void run(String... args) {
        if (repository.count() > 0) {
            return;
        }
        repository.saveAll(List.of(
                new StockItem("SKU-001", "Camiseta basica", 50),
                new StockItem("SKU-002", "Zapatillas running", 10),
                new StockItem("SKU-003", "Mochila urbana", 0)));
        log.info("Demo stock loaded: SKU-001, SKU-002, SKU-003");
    }
}
