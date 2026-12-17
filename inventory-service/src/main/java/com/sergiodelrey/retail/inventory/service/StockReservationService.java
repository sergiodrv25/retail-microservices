package com.sergiodelrey.retail.inventory.service;

import com.sergiodelrey.retail.inventory.domain.Reservation;
import com.sergiodelrey.retail.inventory.domain.ReservationRepository;
import com.sergiodelrey.retail.inventory.domain.StockItem;
import com.sergiodelrey.retail.inventory.domain.StockItemRepository;
import com.sergiodelrey.retail.inventory.messaging.event.OrderCreatedEvent;
import com.sergiodelrey.retail.inventory.messaging.event.StockResultEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class StockReservationService {

    private static final Logger log = LoggerFactory.getLogger(StockReservationService.class);

    private final StockItemRepository stockRepository;
    private final ReservationRepository reservationRepository;

    public StockReservationService(StockItemRepository stockRepository, ReservationRepository reservationRepository) {
        this.stockRepository = stockRepository;
        this.reservationRepository = reservationRepository;
    }

    /**
     * Reserves every line of the order or none of them. Idempotent: an order that was already
     * processed returns its previous result without touching the stock again.
     */
    public StockResultEvent reserve(OrderCreatedEvent event) {
        Optional<Reservation> previous = reservationRepository.findById(event.orderId());
        if (previous.isPresent()) {
            log.warn("Order already processed ({}), replaying previous result", previous.get().status());
            return StockResultEvent.from(previous.get());
        }

        // The same SKU may appear in several lines: add the quantities up first
        Map<String, Integer> requested = event.items().stream()
                .collect(Collectors.groupingBy(OrderCreatedEvent.Item::sku, LinkedHashMap::new,
                        Collectors.summingInt(OrderCreatedEvent.Item::quantity)));

        List<StockItem> toReserve = new ArrayList<>();
        for (Map.Entry<String, Integer> line : requested.entrySet()) {
            String sku = line.getKey();
            int quantity = line.getValue();
            Optional<StockItem> stockItem = stockRepository.findById(sku);
            if (stockItem.isEmpty()) {
                return reject(event.orderId(), "Unknown SKU " + sku);
            }
            if (!stockItem.get().canReserve(quantity)) {
                return reject(event.orderId(), "Insufficient stock for " + sku + ": requested " + quantity
                        + ", available " + stockItem.get().getAvailable());
            }
            toReserve.add(stockItem.get());
        }

        toReserve.forEach(item -> item.reserve(requested.get(item.getSku())));
        // Known limitation (see README): without a MongoDB replica set there are no multi-document
        // transactions, so these saves are not atomic across SKUs.
        stockRepository.saveAll(toReserve);

        Reservation reservation = reservationRepository.save(Reservation.reserved(event.orderId()));
        log.info("Stock reserved for {} SKUs", toReserve.size());
        return StockResultEvent.from(reservation);
    }

    private StockResultEvent reject(String orderId, String reason) {
        log.info("Order rejected: {}", reason);
        Reservation reservation = reservationRepository.save(Reservation.rejected(orderId, reason));
        return StockResultEvent.from(reservation);
    }
}
