package com.restoos.erp.purchasing.repository;

import com.restoos.erp.purchasing.domain.PurchaseOrder;
import com.restoos.erp.purchasing.domain.PurchaseOrderStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface PurchaseOrderRepository extends JpaRepository<PurchaseOrder, Long> {

    @EntityGraph(attributePaths = "lines")
    Optional<PurchaseOrder> findWithLinesById(Long id);

    @EntityGraph(attributePaths = "lines")
    List<PurchaseOrder> findAllByOrderByCreatedAtDesc();

    @EntityGraph(attributePaths = "lines")
    List<PurchaseOrder> findByStatusInOrderByCreatedAtDesc(Collection<PurchaseOrderStatus> statuses);
}
