package com.restoos.erp.purchasing.repository;

import com.restoos.erp.purchasing.domain.GoodsReceipt;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface GoodsReceiptRepository extends JpaRepository<GoodsReceipt, Long> {

    @EntityGraph(attributePaths = "lines")
    List<GoodsReceipt> findAllByOrderByReceivedAtDesc();

    @EntityGraph(attributePaths = "lines")
    List<GoodsReceipt> findByPurchaseOrderIdOrderByReceivedAtDesc(Long purchaseOrderId);
}
