package com.restoos.service.fixture;

import com.restoos.shared.contract.OrderContract;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Parallel-development OrderContract test double (06-PARALLEL-DEVELOPMENT-AND-CONTRACT-STRATEGY.md).
 * Provides deterministic 5-state + item-level order snapshots for KDS/Waiter testing until T-03.1 merges.
 */
public class SyntheticOrderFixtureSource implements OrderContract {

    private final Map<Long, OrderView> orders;

    public SyntheticOrderFixtureSource() {
        Instant now = Instant.now();
        OrderView placedOrder = new OrderView(
                1001L,
                501L,
                4L,
                "PLACED",
                new BigDecimal("425.00"),
                now.minus(3, ChronoUnit.MINUTES),
                List.of(
                        new OrderItemView(2001L, 101L, "Paneer Tikka Masala", 1, new BigDecimal("340.00"), "PLACED"),
                        new OrderItemView(2002L, 102L, "Butter Garlic Naan", 1, new BigDecimal("85.00"), "PLACED")
                )
        );
        OrderView partialReadyOrder = new OrderView(
                1002L,
                501L,
                4L,
                "PREPARING",
                new BigDecimal("640.00"),
                now.minus(8, ChronoUnit.MINUTES),
                List.of(
                        new OrderItemView(2003L, 104L, "Fresh Lime Soda", 2, new BigDecimal("110.00"), "READY"),
                        new OrderItemView(2004L, 103L, "Smoked Tandoori Chicken", 1, new BigDecimal("420.00"), "PREPARING")
                )
        );
        OrderView fullyReadyOrder = new OrderView(
                1003L,
                502L,
                2L,
                "READY",
                new BigDecimal("340.00"),
                now.minus(12, ChronoUnit.MINUTES),
                List.of(
                        new OrderItemView(2005L, 101L, "Paneer Tikka Masala", 1, new BigDecimal("340.00"), "READY")
                )
        );
        this.orders = Map.of(
                placedOrder.orderId(), placedOrder,
                partialReadyOrder.orderId(), partialReadyOrder,
                fullyReadyOrder.orderId(), fullyReadyOrder
        );
    }

    @Override
    public Optional<OrderView> findOrder(Long orderId) {
        if (orderId == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(orders.get(orderId));
    }

    @Override
    public List<OrderView> findOrdersBySession(Long tableSessionId) {
        if (tableSessionId == null) {
            return List.of();
        }
        return orders.values().stream()
                .filter(o -> o.tableSessionId().equals(tableSessionId))
                .toList();
    }

    public List<OrderView> listAllFixtures() {
        return List.copyOf(orders.values());
    }
}
