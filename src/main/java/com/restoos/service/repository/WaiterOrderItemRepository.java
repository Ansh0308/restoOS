package com.restoos.service.repository;

import com.restoos.ordering.domain.OrderItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface WaiterOrderItemRepository extends JpaRepository<OrderItem, Long> {

    @Query("SELECT oi FROM OrderItem oi JOIN FETCH oi.order o LEFT JOIN FETCH o.items WHERE oi.id = :id")
    Optional<OrderItem> findWithOrderAndSiblingsById(@Param("id") Long id);
}
