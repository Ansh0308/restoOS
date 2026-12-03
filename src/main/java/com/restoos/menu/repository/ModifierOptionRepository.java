package com.restoos.menu.repository;

import com.restoos.menu.domain.ModifierOption;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface ModifierOptionRepository extends JpaRepository<ModifierOption, Long> {

    List<ModifierOption> findByModifierGroupIdInOrderByIdAsc(Collection<Long> groupIds);
}
