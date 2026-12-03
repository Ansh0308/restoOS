package com.restoos.service.repository;

import com.restoos.service.domain.DeliveryClaim;
import com.restoos.service.domain.DeliveryClaimStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface DeliveryClaimRepository extends JpaRepository<DeliveryClaim, Long> {

    @EntityGraph(attributePaths = "items")
    Optional<DeliveryClaim> findWithItemsById(Long id);

    @EntityGraph(attributePaths = "items")
    List<DeliveryClaim> findByWaiterIdAndStatusOrderByClaimedAtAsc(Long waiterId, DeliveryClaimStatus status);

    @EntityGraph(attributePaths = "items")
    List<DeliveryClaim> findByStatusOrderByClaimedAtAsc(DeliveryClaimStatus status);

    @EntityGraph(attributePaths = "items")
    List<DeliveryClaim> findByOrderIdInAndStatus(Collection<Long> orderIds, DeliveryClaimStatus status);
}
