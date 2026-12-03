package com.restoos.billing.domain;

/**
 * Combined session bill lifecycle states (kept independent from OrderStatus and TableSessionStatus).
 */
public enum BillStatus {
    UNPAID,
    PAYMENT_PENDING,
    PAID,
    SETTLED_ZERO,
    PARTIALLY_REFUNDED,
    REFUNDED
}

