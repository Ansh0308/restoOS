package com.restoos.kitchen.domain;

/**
 * Separate preparation-issue lifecycle (OPEN -> RESOLVED / CANCELLED) outside the 5-state Order machine (ADR-005).
 */
public enum PreparationIssueStatus {
    OPEN,
    RESOLVED,
    CANCELLED;

    public boolean isBlocking() {
        return this == OPEN;
    }
}
