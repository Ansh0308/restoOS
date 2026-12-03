package com.restoos.menu.repository;

import com.restoos.menu.domain.ModifierGroup;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ModifierGroupRepository extends JpaRepository<ModifierGroup, Long> {

    List<ModifierGroup> findByMenuItemIdOrderByIdAsc(Long menuItemId);
}
