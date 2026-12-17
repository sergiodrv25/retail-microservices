package com.sergiodelrey.retail.inventory.service;

import com.sergiodelrey.retail.inventory.domain.Reservation;
import com.sergiodelrey.retail.inventory.domain.ReservationRepository;
import com.sergiodelrey.retail.inventory.domain.StockItem;
import com.sergiodelrey.retail.inventory.domain.StockItemRepository;
import com.sergiodelrey.retail.inventory.messaging.event.OrderCreatedEvent;
import com.sergiodelrey.retail.inventory.messaging.event.StockResultEvent;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StockReservationServiceTest {

    @Mock
    private StockItemRepository stockRepository;

    @Mock
    private ReservationRepository reservationRepository;

    @InjectMocks
    private StockReservationService service;

    @Test
    void reservesStockWhenThereAreEnoughUnits() {
        StockItem shirt = new StockItem("SKU-001", "Camiseta basica", 10);
        when(reservationRepository.findById("order-1")).thenReturn(Optional.empty());
        when(stockRepository.findById("SKU-001")).thenReturn(Optional.of(shirt));
        when(reservationRepository.save(any(Reservation.class))).thenAnswer(invocation -> invocation.getArgument(0));

        StockResultEvent result = service.reserve(order("order-1", item("SKU-001", 3)));

        assertThat(result.status()).isEqualTo(StockResultEvent.Status.RESERVED);
        assertThat(shirt.getAvailable()).isEqualTo(7);
        verify(stockRepository).saveAll(List.of(shirt));
    }

    @Test
    void addsUpRepeatedSkusBeforeChecking() {
        StockItem shoes = new StockItem("SKU-002", "Zapatillas running", 5);
        when(reservationRepository.findById("order-2")).thenReturn(Optional.empty());
        when(stockRepository.findById("SKU-002")).thenReturn(Optional.of(shoes));
        when(reservationRepository.save(any(Reservation.class))).thenAnswer(invocation -> invocation.getArgument(0));

        // 3 + 3 = 6 units requested, only 5 available
        StockResultEvent result = service.reserve(order("order-2", item("SKU-002", 3), item("SKU-002", 3)));

        assertThat(result.status()).isEqualTo(StockResultEvent.Status.REJECTED);
        assertThat(shoes.getAvailable()).isEqualTo(5);
        verify(stockRepository, never()).saveAll(any());
    }

    @Test
    void rejectsWithoutTouchingStockWhenOneLineCannotBeServed() {
        StockItem shirt = new StockItem("SKU-001", "Camiseta basica", 10);
        StockItem backpack = new StockItem("SKU-003", "Mochila urbana", 0);
        when(reservationRepository.findById("order-3")).thenReturn(Optional.empty());
        when(stockRepository.findById("SKU-001")).thenReturn(Optional.of(shirt));
        when(stockRepository.findById("SKU-003")).thenReturn(Optional.of(backpack));
        when(reservationRepository.save(any(Reservation.class))).thenAnswer(invocation -> invocation.getArgument(0));

        StockResultEvent result = service.reserve(order("order-3", item("SKU-001", 1), item("SKU-003", 1)));

        assertThat(result.status()).isEqualTo(StockResultEvent.Status.REJECTED);
        assertThat(result.reason()).contains("SKU-003");
        assertThat(shirt.getAvailable()).isEqualTo(10);
        verify(stockRepository, never()).saveAll(any());
    }

    @Test
    void rejectsUnknownSku() {
        when(reservationRepository.findById("order-4")).thenReturn(Optional.empty());
        when(stockRepository.findById("SKU-999")).thenReturn(Optional.empty());
        when(reservationRepository.save(any(Reservation.class))).thenAnswer(invocation -> invocation.getArgument(0));

        StockResultEvent result = service.reserve(order("order-4", item("SKU-999", 1)));

        assertThat(result.status()).isEqualTo(StockResultEvent.Status.REJECTED);
        assertThat(result.reason()).isEqualTo("Unknown SKU SKU-999");
    }

    @Test
    void replaysPreviousResultWhenTheSameOrderArrivesTwice() {
        when(reservationRepository.findById("order-1"))
                .thenReturn(Optional.of(new Reservation("order-1", Reservation.Status.RESERVED, null, Instant.now())));

        StockResultEvent result = service.reserve(order("order-1", item("SKU-001", 3)));

        assertThat(result.status()).isEqualTo(StockResultEvent.Status.RESERVED);
        verifyNoInteractions(stockRepository);
    }

    private static OrderCreatedEvent order(String orderId, OrderCreatedEvent.Item... items) {
        return new OrderCreatedEvent(orderId, "customer-1", List.of(items), Instant.now());
    }

    private static OrderCreatedEvent.Item item(String sku, int quantity) {
        return new OrderCreatedEvent.Item(sku, quantity);
    }
}
