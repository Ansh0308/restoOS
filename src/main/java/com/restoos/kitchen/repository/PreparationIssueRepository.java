package com.restoos.kitchen.repository;

import com.restoos.kitchen.domain.PreparationIssue;
import com.restoos.kitchen.domain.PreparationIssueStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface PreparationIssueRepository extends JpaRepository<PreparationIssue, Long> {

    List<PreparationIssue> findByOrderIdOrderByCreatedAtDesc(Long orderId);

    List<PreparationIssue> findByOrderIdAndStatus(Long orderId, PreparationIssueStatus status);

    List<PreparationIssue> findByOrderIdInAndStatus(Collection<Long> orderIds, PreparationIssueStatus status);

    List<PreparationIssue> findByStatusOrderByCreatedAtAsc(PreparationIssueStatus status);

    boolean existsByOrderIdAndStatus(Long orderId, PreparationIssueStatus status);
}
