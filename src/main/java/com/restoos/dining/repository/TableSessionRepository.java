package com.restoos.dining.repository;

import com.restoos.dining.domain.TableSession;
import com.restoos.dining.domain.TableSessionStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface TableSessionRepository extends JpaRepository<TableSession, Long> {

    Optional<TableSession> findByDiningTableIdAndStatusIn(
            Long diningTableId,
            Collection<TableSessionStatus> statuses
    );

    List<TableSession> findAllByStatusInOrderByOpenedAtDesc(Collection<TableSessionStatus> statuses);
}

