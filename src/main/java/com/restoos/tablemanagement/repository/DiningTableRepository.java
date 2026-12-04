package com.restoos.tablemanagement.repository;

import com.restoos.tablemanagement.domain.DiningTable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface DiningTableRepository extends JpaRepository<DiningTable, Long> {

    @Query("SELECT t FROM DiningTable t LEFT JOIN FETCH t.diningArea ORDER BY t.tableCode ASC")
    List<DiningTable> findAllWithAreaOrdered();

    @Query("SELECT t FROM DiningTable t LEFT JOIN FETCH t.diningArea WHERE t.id = :id")
    Optional<DiningTable> findWithAreaById(Long id);

    boolean existsByTableCodeIgnoreCase(String tableCode);

    Optional<DiningTable> findByTableCodeIgnoreCase(String tableCode);
}
