package com.restoos.ordering.domain;

/**
 * Item-level preparation and delivery lifecycle states.
 */
public enum OrderItemStatus {
    PLACED,
    ACCEPTED,
    PREPARING,
    READY,
    SERVED,
    REJECTED,
    CANCELLED;

    public boolean isActive() {
        return this != REJECTED && this != CANCELLED;
    }
}

