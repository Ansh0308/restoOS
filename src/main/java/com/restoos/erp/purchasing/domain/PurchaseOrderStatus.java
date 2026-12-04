package com.restoos.erp.purchasing.domain;

/**
 * Purchase Order lifecycle states (FR-034).
 */
public enum PurchaseOrderStatus {
    DRAFT,
    ORDERED,
    PARTIALLY_RECEIVED,
    RECEIVED,
    CANCELLED;

    public boolean isReceivable() {
        return this == ORDERED || this == PARTIALLY_RECEIVED;
    }
}
