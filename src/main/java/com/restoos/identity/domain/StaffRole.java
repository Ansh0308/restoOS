package com.restoos.identity.domain;

/**
 * Approved RestoOS staff roles with least-privilege descriptions (OWN-10, FR-024).
 */
public enum StaffRole {
    OWNER("Owner", "Full restaurant configuration, staff/role management, billing, payments, refunds, and analytics."),
    MANAGER("Manager", "Operational oversight, session recovery, post-acceptance cancellations, refunds, and reports."),
    KITCHEN_STAFF("Kitchen Staff", "Kitchen Display System (KDS) access: accept/reject orders, update item readiness, flag prep issues."),
    WAITER("Waiter", "Generalised floor dashboard: open/recover table sessions, claim & deliver ready items, resolve service calls."),
    CASHIER("Cashier", "Counter billing & settlement: view combined bills, record manual cash payments, print receipts.");

    private final String displayName;
    private final String description;

    StaffRole(String displayName, String description) {
        this.displayName = displayName;
        this.description = description;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getDescription() {
        return description;
    }
}

