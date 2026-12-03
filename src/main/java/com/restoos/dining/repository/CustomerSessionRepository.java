package com.restoos.dining.repository;

import com.restoos.dining.domain.CustomerSession;
import com.restoos.dining.domain.CustomerSessionStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface CustomerSessionRepository extends JpaRepository<CustomerSession, Long> {

    Optional<CustomerSession> findByTableSessionIdAndStatus(Long tableSessionId, CustomerSessionStatus status);

    List<CustomerSession> findAllByTableSessionIdAndStatus(Long tableSessionId, CustomerSessionStatus status);

    @Query("""
            SELECT cs FROM CustomerSession cs
            JOIN FETCH cs.tableSession ts
            WHERE cs.sessionTokenHash = :tokenHash
              AND cs.status = com.restoos.dining.domain.CustomerSessionStatus.ACTIVE
              AND ts.status <> com.restoos.dining.domain.TableSessionStatus.CLOSED
            """)
    Optional<CustomerSession> findActiveWithOpenSessionByTokenHash(String tokenHash);
}

