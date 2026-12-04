package com.restoos.erp.purchasing.repository;

import com.restoos.erp.purchasing.domain.Vendor;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface VendorRepository extends JpaRepository<Vendor, Long> {

    boolean existsByNameIgnoreCase(String name);

    List<Vendor> findAllByOrderByNameAsc();

    List<Vendor> findByActiveTrueOrderByNameAsc();
}
