package com.restoos.service.domain;

/**
 * Item-level status within a DeliveryClaim (ADR-006, uq_active_claim_per_order_item).
 */
public enum DeliveryClaimItemStatus {
    CLAIMED,
    SERVED,
    RELEASED
}
