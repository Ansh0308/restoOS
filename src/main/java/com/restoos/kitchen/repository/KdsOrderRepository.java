package com.restoos.kitchen.repository;

import com.restoos.ordering.domain.Order;
import com.restoos.ordering.domain.OrderStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface KdsOrderRepository extends JpaRepository<Order, Long> {

    @EntityGraph(attributePaths = "items")
    List<Order> findByStatusInOrderByPlacedAtAsc(Collection<OrderStatus> statuses);

    @EntityGraph(attributePaths = "items")
    Optional<Order> findWithItemsById(Long id);
}
