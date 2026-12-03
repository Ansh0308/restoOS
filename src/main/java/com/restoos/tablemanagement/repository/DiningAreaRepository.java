package com.restoos.tablemanagement.repository;

import com.restoos.tablemanagement.domain.DiningArea;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DiningAreaRepository extends JpaRepository<DiningArea, Long> {

    List<DiningArea> findAllByOrderByDisplayOrderAscNameAsc();

    boolean existsByNameIgnoreCase(String name);
}
