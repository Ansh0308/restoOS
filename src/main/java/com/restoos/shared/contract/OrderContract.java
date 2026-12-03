package com.restoos.shared.contract;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * Cross-module contract exposing immutable order snapshots to kitchen, service, and reporting.
 * Implemented by Ansh's ordering module; simulated by Bhavin's SyntheticOrderFixtureSource in EXEC-03.
 */
public interface OrderContract {

    Optional<OrderView> findOrder(Long orderId);

    List<OrderView> findOrdersBySession(Long tableSessionId);

    record OrderView(
            Long orderId,
            Long tableSessionId,
            Long tableId,
            String status,
            BigDecimal subtotalAmount,
            Instant placedAt,
            List<OrderItemView> items
    ) {
    }

    record OrderItemView(
            Long orderItemId,
            Long menuItemId,
            String itemNameSnapshot,
            int quantity,
            BigDecimal unitPriceSnapshot,
            String itemStatus
    ) {
    }
}

