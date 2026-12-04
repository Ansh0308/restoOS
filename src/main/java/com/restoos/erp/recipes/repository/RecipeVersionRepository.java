package com.restoos.erp.recipes.repository;

import com.restoos.erp.recipes.domain.RecipeVersion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface RecipeVersionRepository extends JpaRepository<RecipeVersion, Long> {
    Optional<RecipeVersion> findTopByRecipeIdOrderByVersionNumberDesc(Long recipeId);
    List<RecipeVersion> findByRecipeIdOrderByVersionNumberDesc(Long recipeId);
}

