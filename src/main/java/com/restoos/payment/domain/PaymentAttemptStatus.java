package com.restoos.payment.domain;

public enum PaymentAttemptStatus {
    INITIATED,
    PENDING,
    SUCCESSFUL,
    FAILED,
    EXPIRED,
    CONFLICT_RECONCILIATION_REQUIRED
}

