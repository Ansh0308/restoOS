package com.restoos.service.domain;

/**
 * Supported customer waiter assistance request types (FR-014).
 */
public enum ServiceRequestType {
    CALL_WAITER("Call Waiter"),
    WATER_REFILL("Water Refill"),
    CUTLERY("Cutlery & Napkins"),
    BILL_ASSISTANCE("Bill Assistance"),
    OTHER("Other Assistance");

    private final String label;

    ServiceRequestType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
