package com.sergiodelrey.retail.inventory.api;

import com.sergiodelrey.retail.inventory.domain.StockItem;
import com.sergiodelrey.retail.inventory.service.StockService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PositiveOrZero;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/stock")
public class StockController {

    public record StockRequest(@NotBlank String name, @PositiveOrZero int available) {
    }

    public record StockResponse(String sku, String name, int available) {

        static StockResponse from(StockItem item) {
            return new StockResponse(item.getSku(), item.getName(), item.getAvailable());
        }
    }

    private final StockService stockService;

    public StockController(StockService stockService) {
        this.stockService = stockService;
    }

    @GetMapping
    public List<StockResponse> list() {
        return stockService.findAll().stream().map(StockResponse::from).toList();
    }

    @GetMapping("/{sku}")
    public StockResponse get(@PathVariable String sku) {
        return StockResponse.from(stockService.findBySku(sku));
    }

    @PutMapping("/{sku}")
    public StockResponse upsert(@PathVariable String sku, @Valid @RequestBody StockRequest request) {
        return StockResponse.from(stockService.upsert(sku, request.name(), request.available()));
    }
}
