package com.restoos.tablemanagement.repository;

import com.restoos.tablemanagement.domain.TableQrIdentity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface TableQrIdentityRepository extends JpaRepository<TableQrIdentity, Long> {

    Optional<TableQrIdentity> findByDiningTableIdAndActiveTrue(Long diningTableId);

    @Query("SELECT q FROM TableQrIdentity q JOIN FETCH q.diningTable t LEFT JOIN FETCH t.diningArea WHERE q.tokenHash = :tokenHash AND q.active = true")
    Optional<TableQrIdentity> findActiveWithTableByTokenHash(@Param("tokenHash") String tokenHash);

    List<TableQrIdentity> findByDiningTableIdOrderByCreatedAtDesc(Long diningTableId);

    List<TableQrIdentity> findAllByActiveTrue();
}
