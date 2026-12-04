package com.restoos.erp.inventory.repository;

import com.restoos.erp.inventory.domain.StockReservation;
import com.restoos.erp.inventory.domain.StockReservationStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface StockReservationRepository extends JpaRepository<StockReservation, Long> {
    List<StockReservation> findByOrderIdAndStatus(Long orderId, StockReservationStatus status);
    List<StockReservation> findByOrderIdOrderByIdAsc(Long orderId);
}

