package com.restoos.ordering.domain;

/**
 * Approved 5-state order lifecycle plus REJECTED and CANCELLED exceptional outcomes.
 */
public enum OrderStatus {
    PLACED,
    ACCEPTED,
    PREPARING,
    READY,
    SERVED,
    REJECTED,
    CANCELLED;

    public boolean isTerminal() {
        return this == SERVED || this == REJECTED || this == CANCELLED;
    }

    public boolean isBillable() {
        return this != REJECTED && this != CANCELLED;
    }
}

