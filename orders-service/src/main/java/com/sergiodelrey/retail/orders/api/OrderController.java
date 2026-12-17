package com.sergiodelrey.retail.orders.api;

import com.sergiodelrey.retail.orders.api.dto.CreateOrderRequest;
import com.sergiodelrey.retail.orders.api.dto.OrderResponse;
import com.sergiodelrey.retail.orders.domain.Order;
import com.sergiodelrey.retail.orders.service.OrderService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    /**
     * Creates the order as PENDING and returns straight away: the stock reservation happens
     * asynchronously through Kafka, and the client polls GET /api/orders/{id} to see the result.
     */
    @PostMapping
    public ResponseEntity<OrderResponse> create(@Valid @RequestBody CreateOrderRequest request) {
        Order order = orderService.create(request);
        return ResponseEntity.created(URI.create("/api/orders/" + order.getId()))
                .body(OrderResponse.from(order));
    }

    @GetMapping("/{id}")
    public OrderResponse get(@PathVariable String id) {
        return OrderResponse.from(orderService.findById(id));
    }

    @GetMapping
    public List<OrderResponse> list(@RequestParam(required = false) String customerId) {
        return orderService.findAll(customerId).stream().map(OrderResponse::from).toList();
    }
}
