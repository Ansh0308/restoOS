package com.restoos.billing.repository;

import com.restoos.billing.domain.Bill;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BillRepository extends JpaRepository<Bill, Long> {

    @EntityGraph(attributePaths = "lines")
    Optional<Bill> findByTableSessionId(Long tableSessionId);

    @EntityGraph(attributePaths = "lines")
    Optional<Bill> findWithLinesById(Long id);

    List<Bill> findAllByOrderByUpdatedAtDesc();
}

