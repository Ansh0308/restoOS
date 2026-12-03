package com.restoos.service.domain;

/**
 * Independent service request lifecycle (10-BUSINESS-RULES-AND-STATE-LIFECYCLES.md).
 */
public enum ServiceRequestStatus {
    PENDING,
    ACKNOWLEDGED,
    RESOLVED
}
