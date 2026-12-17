package com.sergiodelrey.retail.orders.service;

import com.sergiodelrey.retail.orders.api.dto.CreateOrderRequest;
import com.sergiodelrey.retail.orders.domain.Order;
import com.sergiodelrey.retail.orders.domain.OrderLine;
import com.sergiodelrey.retail.orders.domain.OrderNotFoundException;
import com.sergiodelrey.retail.orders.domain.OrderRepository;
import com.sergiodelrey.retail.orders.domain.OrderStatus;
import com.sergiodelrey.retail.orders.messaging.OrderEventPublisher;
import com.sergiodelrey.retail.orders.messaging.event.StockResultEvent;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock
    private OrderRepository repository;

    @Mock
    private OrderEventPublisher publisher;

    @InjectMocks
    private OrderService orderService;

    @Test
    void createsPendingOrderAndPublishesEvent() {
        when(repository.save(any(Order.class))).thenAnswer(invocation -> {
            Order order = invocation.getArgument(0);
            ReflectionTestUtils.setField(order, "id", "order-1");
            return order;
        });

        Order order = orderService.create(new CreateOrderRequest("customer-1",
                List.of(new CreateOrderRequest.Line("SKU-001", 2))));

        assertThat(order.getId()).isEqualTo("order-1");
        assertThat(order.getStatus()).isEqualTo(OrderStatus.PENDING);
        assertThat(order.getLines()).containsExactly(new OrderLine("SKU-001", 2));
        verify(publisher).publishOrderCreated(order);
    }

    @Test
    void confirmsOrderWhenStockIsReserved() {
        Order order = pendingOrder();
        when(repository.findById("order-1")).thenReturn(Optional.of(order));
        when(repository.save(order)).thenReturn(order);

        Order result = orderService.applyStockResult(
                new StockResultEvent("order-1", StockResultEvent.Status.RESERVED, null));

        assertThat(result.getStatus()).isEqualTo(OrderStatus.CONFIRMED);
    }

    @Test
    void rejectsOrderWithReasonWhenStockIsRejected() {
        Order order = pendingOrder();
        when(repository.findById("order-1")).thenReturn(Optional.of(order));
        when(repository.save(order)).thenReturn(order);

        Order result = orderService.applyStockResult(
                new StockResultEvent("order-1", StockResultEvent.Status.REJECTED, "Insufficient stock for SKU-003"));

        assertThat(result.getStatus()).isEqualTo(OrderStatus.REJECTED);
        assertThat(result.getRejectionReason()).isEqualTo("Insufficient stock for SKU-003");
    }

    @Test
    void ignoresDuplicateResultForAnOrderAlreadyResolved() {
        Order order = pendingOrder();
        order.confirm();
        when(repository.findById("order-1")).thenReturn(Optional.of(order));
        when(repository.save(order)).thenReturn(order);

        Order result = orderService.applyStockResult(
                new StockResultEvent("order-1", StockResultEvent.Status.REJECTED, "late duplicate"));

        assertThat(result.getStatus()).isEqualTo(OrderStatus.CONFIRMED);
    }

    @Test
    void failsWhenOrderDoesNotExist() {
        when(repository.findById("missing")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> orderService.applyStockResult(
                new StockResultEvent("missing", StockResultEvent.Status.RESERVED, null)))
                .isInstanceOf(OrderNotFoundException.class);
    }

    private static Order pendingOrder() {
        Order order = Order.create("customer-1", List.of(new OrderLine("SKU-001", 1)));
        ReflectionTestUtils.setField(order, "id", "order-1");
        return order;
    }
}
