package com.sergiodelrey.retail.orders.service;

import com.sergiodelrey.retail.orders.api.dto.CreateOrderRequest;
import com.sergiodelrey.retail.orders.domain.Order;
import com.sergiodelrey.retail.orders.domain.OrderLine;
import com.sergiodelrey.retail.orders.domain.OrderNotFoundException;
import com.sergiodelrey.retail.orders.domain.OrderRepository;
import com.sergiodelrey.retail.orders.messaging.OrderEventPublisher;
import com.sergiodelrey.retail.orders.messaging.event.StockResultEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class OrderService {

    private static final Logger log = LoggerFactory.getLogger(OrderService.class);

    private final OrderRepository repository;
    private final OrderEventPublisher publisher;

    public OrderService(OrderRepository repository, OrderEventPublisher publisher) {
        this.repository = repository;
        this.publisher = publisher;
    }

    public Order create(CreateOrderRequest request) {
        List<OrderLine> lines = request.lines().stream()
                .map(line -> new OrderLine(line.sku(), line.quantity()))
                .toList();

        Order order = repository.save(Order.create(request.customerId(), lines));

        try (MDC.MDCCloseable ignored = MDC.putCloseable("orderId", order.getId())) {
            log.info("Order created for customer {} with {} lines", order.getCustomerId(), lines.size());
            // Known limitation (see README): saving and publishing are two separate writes.
            // The transactional outbox pattern would make them atomic.
            publisher.publishOrderCreated(order);
        }
        return order;
    }

    public Order findById(String id) {
        return repository.findById(id).orElseThrow(() -> new OrderNotFoundException(id));
    }

    public List<Order> findAll(String customerId) {
        if (customerId != null && !customerId.isBlank()) {
            return repository.findByCustomerIdOrderByCreatedAtDesc(customerId);
        }
        return repository.findAll(Sort.by(Sort.Direction.DESC, "createdAt"));
    }

    public Order applyStockResult(StockResultEvent event) {
        Order order = findById(event.orderId());
        switch (event.status()) {
            case RESERVED -> order.confirm();
            case REJECTED -> order.reject(event.reason());
        }
        Order saved = repository.save(order);
        log.info("Order is now {}", saved.getStatus());
        return saved;
    }
}
