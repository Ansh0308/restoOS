package com.restoos.erp.recipes.repository;

import com.restoos.erp.recipes.domain.Recipe;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface RecipeRepository extends JpaRepository<Recipe, Long> {
    Optional<Recipe> findByMenuItemId(Long menuItemId);
    List<Recipe> findAllByOrderByNameAsc();
}

