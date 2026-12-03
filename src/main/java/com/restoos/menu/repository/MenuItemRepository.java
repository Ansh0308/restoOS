package com.restoos.menu.repository;

import com.restoos.menu.domain.MenuItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface MenuItemRepository extends JpaRepository<MenuItem, Long> {

    @Query("SELECT i FROM MenuItem i JOIN FETCH i.category c WHERE i.active = true ORDER BY c.displayOrder ASC, i.name ASC")
    List<MenuItem> findAllActiveWithCategory();

    @Query("SELECT i FROM MenuItem i JOIN FETCH i.category c WHERE i.active = true AND i.available = true AND c.active = true ORDER BY c.displayOrder ASC, i.name ASC")
    List<MenuItem> findAllSellableWithCategory();

    @Query("SELECT i FROM MenuItem i JOIN FETCH i.category c WHERE i.id IN :ids AND i.active = true AND i.available = true AND c.active = true")
    List<MenuItem> findSellableByIds(@Param("ids") Collection<Long> ids);

    @Query("SELECT i FROM MenuItem i JOIN FETCH i.category c WHERE i.id = :id AND i.active = true AND c.active = true")
    Optional<MenuItem> findActiveWithCategoryById(@Param("id") Long id);
}
