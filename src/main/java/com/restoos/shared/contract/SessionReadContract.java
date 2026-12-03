package com.restoos.shared.contract;

import java.time.Instant;
import java.util.Optional;

/**
 * Cross-module read contract for active TableSession state.
 * Implemented by Ansh's dining module.
 */
public interface SessionReadContract {

    Optional<ActiveSessionView> findActiveSessionByTableId(Long tableId);

    Optional<ActiveSessionView> findSessionById(Long tableSessionId);

    boolean isSessionOpen(Long tableSessionId);

    record ActiveSessionView(
            Long tableSessionId,
            Long tableId,
            String tableCode,
            String status,
            Instant openedAt
    ) {
    }
}

