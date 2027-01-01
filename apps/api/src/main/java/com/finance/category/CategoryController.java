package com.finance.category;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.security.Principal;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/categories")
class CategoryController {

    private final Categories categories;

    CategoryController(Categories categories) {
        this.categories = categories;
    }

    @GetMapping
    List<CategoryResponse> list(Principal principal) {
        return categories.list(userId(principal));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    CategoryResponse create(@Valid @RequestBody CreateCategoryRequest request, Principal principal) {
        return categories.create(userId(principal), request);
    }

    @PatchMapping("/{id}")
    CategoryResponse update(@PathVariable UUID id, @Valid @RequestBody UpdateCategoryRequest request,
            Principal principal) {
        return categories.update(userId(principal), id, request);
    }

    /** Arquiva: o histórico que usa a categoria continua com ela. */
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void archive(@PathVariable UUID id, Principal principal) {
        categories.archive(userId(principal), id);
    }

    private static UUID userId(Principal principal) {
        return UUID.fromString(principal.getName());
    }

    /** @param parentId ausente cria uma categoria de primeiro nível */
    record CreateCategoryRequest(
            @NotBlank @Size(max = 100) @Pattern(regexp = "\\P{Cntrl}*") String name,
            @NotNull CategoryType type,
            UUID parentId) {
    }

    /** @param parentId ausente leva a categoria ao primeiro nível */
    record UpdateCategoryRequest(
            @NotBlank @Size(max = 100) @Pattern(regexp = "\\P{Cntrl}*") String name,
            UUID parentId,
            @NotNull Long version) {
    }

    record CategoryResponse(@NotNull UUID id, UUID parentId, @NotNull String name, @NotNull CategoryType type,
            @NotNull long version, @NotNull boolean archived) {
    }
}
