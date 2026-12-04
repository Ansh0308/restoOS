package com.restoos.erp.purchasing.domain;

/**
 * Manual stock count & write-off adjustment types (FR-035).
 */
public enum AdjustmentType {
    AUDIT_SURPLUS(true),
    OPENING_BALANCE(true),
    AUDIT_SHRINKAGE(false),
    DAMAGE_WRITE_OFF(false);

    private final boolean positiveDeltaRequired;

    AdjustmentType(boolean positiveDeltaRequired) {
        this.positiveDeltaRequired = positiveDeltaRequired;
    }

    public boolean requiresPositiveDelta() {
        return positiveDeltaRequired;
    }
}
