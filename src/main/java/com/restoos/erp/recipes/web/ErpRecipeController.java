package com.restoos.erp.recipes.web;

import com.restoos.erp.recipes.service.RecipeService;
import com.restoos.identity.service.StaffPrincipal;
import com.restoos.shared.domain.DomainException;
import com.restoos.shared.web.ApiErrorResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * Phase 3 ERP Recipes / BOM API (FR-033, SUP-INV-001).
 */
@RestController
@RequestMapping("/api/erp/recipes")
@PreAuthorize("hasAnyRole('MANAGER', 'OWNER')")
public class ErpRecipeController {

    private final RecipeService recipeService;

    public ErpRecipeController(RecipeService recipeService) {
        this.recipeService = recipeService;
    }

    @GetMapping
    public List<RecipeService.RecipeSummaryView> listRecipes() {
        return recipeService.listRecipes();
    }

    @GetMapping("/{recipeId}")
    public RecipeService.RecipeDetailView getRecipe(@PathVariable Long recipeId) {
        return recipeService.getRecipeDetail(recipeId);
    }

    @PostMapping
    public ResponseEntity<RecipeService.RecipeDetailView> publishRecipeVersion(
            @Valid @RequestBody PublishRecipeRequest request,
            @AuthenticationPrincipal StaffPrincipal principal
    ) {
        Long staffId = principal != null ? principal.getStaffId() : 1L;
        RecipeService.RecipeDetailView created = recipeService.createOrUpdateRecipeVersion(
                request.menuItemId(),
                request.recipeName(),
                request.yieldServings(),
                request.notes(),
                request.ingredients(),
                staffId
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @ExceptionHandler(DomainException.class)
    public ResponseEntity<ApiErrorResponse> handleDomain(DomainException ex, HttpServletRequest request) {
        return ResponseEntity.status(ex.getStatus())
                .body(new ApiErrorResponse(
                        Instant.now(), ex.getStatus().value(), ex.getErrorCode(), ex.getMessage(), request.getRequestURI(), Map.of()));
    }

    public record PublishRecipeRequest(
            @NotNull Long menuItemId,
            String recipeName,
            BigDecimal yieldServings,
            String notes,
            @NotEmpty List<RecipeService.IngredientRequirement> ingredients
    ) {
    }
}
