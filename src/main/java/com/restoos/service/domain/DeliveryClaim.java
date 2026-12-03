package com.restoos.service.domain;

import com.restoos.shared.domain.BaseEntity;
import com.restoos.shared.domain.DomainException;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Mandatory waiter pickup claim aggregate (Q-P2-06, ADR-006).
 * Tracks one waiter's pickup trip of one or more READY OrderItems before marking them SERVED.
 */
@Entity
@Table(name = "delivery_claims")
public class DeliveryClaim extends BaseEntity {

    @Column(name = "public_id", nullable = false, unique = true, updatable = false)
    private UUID publicId;

    @Column(name = "order_id", nullable = false)
    private Long orderId;

    @Column(name = "table_session_id", nullable = false)
    private Long tableSessionId;

    @Column(name = "dining_table_id", nullable = false)
    private Long diningTableId;

    @Column(name = "waiter_id", nullable = false)
    private Long waiterId;

    @Column(name = "waiter_name", nullable = false, length = 120)
    private String waiterName;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private DeliveryClaimStatus status = DeliveryClaimStatus.CLAIMED;

    @Column(name = "release_reason", length = 255)
    private String releaseReason;

    @Column(name = "claimed_at", nullable = false)
    private Instant claimedAt;

    @Column(name = "released_at")
    private Instant releasedAt;

    @Column(name = "completed_at")
    private Instant completedAt;

    @Version
    @Column(name = "version", nullable = false)
    private Long version = 0L;

    @OneToMany(mappedBy = "deliveryClaim", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<DeliveryClaimItem> items = new ArrayList<>();

    protected DeliveryClaim() {
    }

    public static DeliveryClaim create(
            Long orderId,
            Long tableSessionId,
            Long diningTableId,
            Long waiterId,
            String waiterName,
            List<Long> orderItemIds,
            Instant now
    ) {
        if (orderId == null || tableSessionId == null || diningTableId == null) {
            throw DomainException.badRequest("INVALID_ORDER_CONTEXT", "Valid order and session context is required.");
        }
        if (waiterId == null || waiterName == null || waiterName.isBlank()) {
            throw DomainException.badRequest("WAITER_REQUIRED", "Authenticated waiter identity is required.");
        }
        if (orderItemIds == null || orderItemIds.isEmpty()) {
            throw DomainException.badRequest("NO_ITEMS_SELECTED", "At least one ready item must be selected.");
        }

        DeliveryClaim claim = new DeliveryClaim();
        claim.publicId = UUID.randomUUID();
        claim.orderId = orderId;
        claim.tableSessionId = tableSessionId;
        claim.diningTableId = diningTableId;
        claim.waiterId = waiterId;
        claim.waiterName = waiterName.trim();
        claim.status = DeliveryClaimStatus.CLAIMED;
        claim.claimedAt = now;
        for (Long orderItemId : orderItemIds) {
            claim.items.add(DeliveryClaimItem.claimItem(claim, orderItemId));
        }
        return claim;
    }

    public void markItemServed(
            Long orderItemId,
            Long actingStaffId,
            boolean managerOrOwnerOverride,
            Instant now
    ) {
        assertActiveClaimOwnership(actingStaffId, managerOrOwnerOverride);
        DeliveryClaimItem target = items.stream()
                .filter(i -> Objects.equals(i.getOrderItemId(), orderItemId))
                .findFirst()
                .orElseThrow(() -> DomainException.conflict("ITEM_NOT_IN_CLAIM",
                        "Order item " + orderItemId + " is not in claim #" + getId()));
        target.markServed(now);
        boolean allServed = items.stream().allMatch(i -> i.getStatus() == DeliveryClaimItemStatus.SERVED);
        if (allServed) {
            this.status = DeliveryClaimStatus.COMPLETED;
            this.completedAt = now;
        }
    }

    public void release(
            Long actingStaffId,
            boolean managerOrOwnerOverride,
            String reason,
            Instant now
    ) {
        assertActiveClaimOwnership(actingStaffId, managerOrOwnerOverride);
        this.status = DeliveryClaimStatus.RELEASED;
        this.releaseReason = reason != null && !reason.isBlank() ? reason.trim() : "Released by staff";
        this.releasedAt = now;
        for (DeliveryClaimItem item : items) {
            item.releaseIfClaimed(now);
        }
    }

    public List<Long> activeOrderItemIds() {
        return items.stream()
                .filter(i -> i.getStatus() == DeliveryClaimItemStatus.CLAIMED)
                .map(DeliveryClaimItem::getOrderItemId)
                .toList();
    }

    private void assertActiveClaimOwnership(Long actingStaffId, boolean managerOrOwnerOverride) {
        if (this.status != DeliveryClaimStatus.CLAIMED) {
            throw DomainException.conflict("CLAIM_NOT_ACTIVE",
                    "Delivery claim #" + getId() + " is already " + status);
        }
        if (!Objects.equals(this.waiterId, actingStaffId) && !managerOrOwnerOverride) {
            throw DomainException.conflict("CLAIM_OWNED_BY_ANOTHER_WAITER",
                    "This pickup is currently being collected by " + waiterName + ".");
        }
    }

    public UUID getPublicId() {
        return publicId;
    }

    public Long getOrderId() {
        return orderId;
    }

    public Long getTableSessionId() {
        return tableSessionId;
    }

    public Long getDiningTableId() {
        return diningTableId;
    }

    public Long getWaiterId() {
        return waiterId;
    }

    public String getWaiterName() {
        return waiterName;
    }

    public DeliveryClaimStatus getStatus() {
        return status;
    }

    public String getReleaseReason() {
        return releaseReason;
    }

    public Instant getClaimedAt() {
        return claimedAt;
    }

    public Instant getReleasedAt() {
        return releasedAt;
    }

    public Instant getCompletedAt() {
        return completedAt;
    }

    public Long getVersion() {
        return version;
    }

    public List<DeliveryClaimItem> getItems() {
        return items;
    }
}
