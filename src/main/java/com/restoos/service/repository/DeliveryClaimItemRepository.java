package com.restoos.service.repository;

import com.restoos.service.domain.DeliveryClaimItem;
import com.restoos.service.domain.DeliveryClaimItemStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface DeliveryClaimItemRepository extends JpaRepository<DeliveryClaimItem, Long> {

    @EntityGraph(attributePaths = {"deliveryClaim", "deliveryClaim.items"})
    Optional<DeliveryClaimItem> findWithClaimByOrderItemIdAndStatus(
            Long orderItemId,
            DeliveryClaimItemStatus status
    );

    @EntityGraph(attributePaths = "deliveryClaim")
    List<DeliveryClaimItem> findByOrderItemIdInAndStatus(
            Collection<Long> orderItemIds,
            DeliveryClaimItemStatus status
    );
}
