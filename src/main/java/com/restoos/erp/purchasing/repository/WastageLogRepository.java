package com.restoos.erp.purchasing.repository;

import com.restoos.erp.purchasing.domain.WastageLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface WastageLogRepository extends JpaRepository<WastageLog, Long> {

    List<WastageLog> findAllByOrderByOccurredAtDesc();

    List<WastageLog> findByInventoryItemIdOrderByOccurredAtDesc(Long inventoryItemId);
}
