package com.restoos.kitchen.event;

import java.time.Instant;

/**
 * Published after transaction commit when a PreparationIssue is flagged, resolved, or cancelled (KIT-06).
 */
public record PreparationIssueUpdatedEvent(
        Long issueId,
        Long orderId,
        Long orderItemId,
        String issueType,
        String status,
        Long actorStaffId,
        Instant occurredAt
) {
}
