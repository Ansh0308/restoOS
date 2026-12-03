package com.restoos.ordering.repository;

import com.restoos.ordering.domain.Order;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface OrderRepository extends JpaRepository<Order, Long> {

    @EntityGraph(attributePaths = "items")
    Optional<Order> findWithItemsById(Long id);

    @EntityGraph(attributePaths = "items")
    Optional<Order> findWithItemsByTableSessionIdAndIdempotencyKey(Long tableSessionId, String idempotencyKey);

    @EntityGraph(attributePaths = "items")
    List<Order> findAllByTableSessionIdOrderByPlacedAtDesc(Long tableSessionId);
}

