package com.restoos.ordering.repository;

import com.restoos.ordering.domain.OrderStatusEvent;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface OrderStatusEventRepository extends JpaRepository<OrderStatusEvent, Long> {

    List<OrderStatusEvent> findAllByOrderIdOrderByOccurredAtAsc(Long orderId);
}

