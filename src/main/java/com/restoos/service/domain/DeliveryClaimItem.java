package com.restoos.service.domain;

import com.restoos.shared.domain.BaseEntity;
import com.restoos.shared.domain.DomainException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.Instant;

/**
 * Links a waiter's DeliveryClaim trip to an individual READY OrderItem (ADR-006).
 * Guarded by PostgreSQL partial unique index uq_active_claim_per_order_item WHERE status = 'CLAIMED'.
 */
@Entity
@Table(name = "delivery_claim_items")
public class DeliveryClaimItem extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "delivery_claim_id", nullable = false)
    private DeliveryClaim deliveryClaim;

    @Column(name = "order_item_id", nullable = false)
    private Long orderItemId;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private DeliveryClaimItemStatus status = DeliveryClaimItemStatus.CLAIMED;

    @Column(name = "served_at")
    private Instant servedAt;

    @Column(name = "released_at")
    private Instant releasedAt;

    @Version
    @Column(name = "version", nullable = false)
    private Long version = 0L;

    protected DeliveryClaimItem() {
    }

    static DeliveryClaimItem claimItem(DeliveryClaim claim, Long orderItemId) {
        DeliveryClaimItem item = new DeliveryClaimItem();
        item.deliveryClaim = claim;
        item.orderItemId = orderItemId;
        item.status = DeliveryClaimItemStatus.CLAIMED;
        return item;
    }

    void markServed(Instant now) {
        if (this.status != DeliveryClaimItemStatus.CLAIMED) {
            throw DomainException.conflict("CLAIM_ITEM_NOT_ACTIVE",
                    "Claim item for orderItem " + orderItemId + " is already " + status);
        }
        this.status = DeliveryClaimItemStatus.SERVED;
        this.servedAt = now;
    }

    void releaseIfClaimed(Instant now) {
        if (this.status == DeliveryClaimItemStatus.CLAIMED) {
            this.status = DeliveryClaimItemStatus.RELEASED;
            this.releasedAt = now;
        }
    }

    public DeliveryClaim getDeliveryClaim() {
        return deliveryClaim;
    }

    public Long getOrderItemId() {
        return orderItemId;
    }

    public DeliveryClaimItemStatus getStatus() {
        return status;
    }

    public Instant getServedAt() {
        return servedAt;
    }

    public Instant getReleasedAt() {
        return releasedAt;
    }

    public Long getVersion() {
        return version;
    }
}
