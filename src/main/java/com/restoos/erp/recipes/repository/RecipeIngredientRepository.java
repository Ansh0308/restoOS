package com.restoos.erp.recipes.repository;

import com.restoos.erp.recipes.domain.RecipeIngredient;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RecipeIngredientRepository extends JpaRepository<RecipeIngredient, Long> {
    List<RecipeIngredient> findByRecipeVersionIdOrderByIdAsc(Long recipeVersionId);
}

