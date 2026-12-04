package com.restoos.erp.inventory.repository;

import com.restoos.erp.inventory.domain.UnitOfMeasure;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UnitOfMeasureRepository extends JpaRepository<UnitOfMeasure, Long> {
    Optional<UnitOfMeasure> findByCodeIgnoreCase(String code);
}

