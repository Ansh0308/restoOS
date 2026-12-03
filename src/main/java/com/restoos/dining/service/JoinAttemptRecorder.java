package com.restoos.dining.service;

import com.restoos.dining.domain.TableSession;
import com.restoos.dining.repository.TableSessionRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Persists failed join attempts in a separate transaction so lockout counts survive DomainException rollbacks.
 */
@Component
public class JoinAttemptRecorder {

    private final TableSessionRepository tableSessionRepository;

    public JoinAttemptRecorder(TableSessionRepository tableSessionRepository) {
        this.tableSessionRepository = tableSessionRepository;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public int recordFailure(Long tableSessionId, int maxAttempts) {
        TableSession session = tableSessionRepository.findById(tableSessionId)
                .orElseThrow();
        session.recordFailedJoinAttempt(maxAttempts);
        tableSessionRepository.save(session);
        return session.getJoinAttemptCount();
    }
}

