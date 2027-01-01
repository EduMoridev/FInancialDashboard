package com.finance.category;

import com.finance.category.CategoryController.CategoryResponse;
import com.finance.category.CategoryController.CreateCategoryRequest;
import com.finance.category.CategoryController.UpdateCategoryRequest;
import com.finance.shared.ApiException;
import java.util.List;
import java.util.UUID;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Categorias do proprietário, em dois níveis: categoria e subcategoria. */
@Service
public class Categories {

    private static final String SELECT = """
            SELECT id, parent_id, name, type, version, archived_at IS NOT NULL AS archived FROM categories
            """;

    private final JdbcClient jdbc;

    Categories(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** Diz se a categoria pode ser escolhida agora para classificar algo deste tipo. */
    public boolean isSelectable(UUID userId, UUID id, CategoryType type) {
        return exists("id = ? AND user_id = ? AND type = ? AND archived_at IS NULL", id, userId, type.name());
    }

    public String nameOf(UUID userId, UUID id) {
        return jdbc.sql("SELECT name FROM categories WHERE user_id = ? AND id = ?").params(userId, id)
                .query(String.class).single();
    }

    @Transactional(readOnly = true)
    List<CategoryResponse> list(UUID userId) {
        return jdbc.sql(SELECT + "WHERE user_id = ? ORDER BY lower(name), id").params(userId)
                .query(CategoryResponse.class).list();
    }

    @Transactional
    CategoryResponse create(UUID userId, CreateCategoryRequest request) {
        lockOwner(userId);
        UUID id = UUID.randomUUID();
        checkParent(userId, id, request.parentId(), request.type());
        save("INSERT INTO categories (name, parent_id, type, user_id, id) VALUES (?, ?, ?, ?, ?)",
                request.name().strip(), request.parentId(), request.type().name(), userId, id);
        return find(userId, id);
    }

    @Transactional
    CategoryResponse update(UUID userId, UUID id, UpdateCategoryRequest request) {
        lockOwner(userId);
        CategoryResponse category = find(userId, id);
        if (category.archived()) {
            throw refused("CATEGORY_ARCHIVED", "Esta categoria está arquivada e não aceita mudanças.");
        }
        if (category.version() != request.version()) {
            throw new ApiException(HttpStatus.CONFLICT, "VERSION_CONFLICT",
                    "A categoria mudou depois que esta página foi aberta. Recarregue antes de salvar.");
        }
        checkParent(userId, id, request.parentId(), category.type());
        save("""
                UPDATE categories SET name = ?, parent_id = ?, version = version + 1, updated_at = now()
                WHERE user_id = ? AND id = ?
                """, request.name().strip(), request.parentId(), userId, id);
        return find(userId, id);
    }

    @Transactional
    void archive(UUID userId, UUID id) {
        lockOwner(userId);
        if (find(userId, id).archived()) {
            return;
        }
        if (exists("parent_id = ? AND user_id = ? AND archived_at IS NULL", id, userId)) {
            throw refused("CATEGORY_HAS_CHILDREN", "Arquive ou mova as subcategorias antes de arquivar esta categoria.");
        }
        jdbc.sql("""
                UPDATE categories SET archived_at = now(), version = version + 1, updated_at = now()
                WHERE user_id = ? AND id = ?
                """).params(userId, id).update();
    }

    /** Uma mudança por vez na árvore de cada dono: as regras entre linhas só valem se ninguém a mudar no meio. */
    private void lockOwner(UUID userId) {
        jdbc.sql("SELECT id FROM users WHERE id = ? FOR NO KEY UPDATE").params(userId).query(UUID.class).single();
    }

    /** Com só dois níveis não há ciclo: quem está dentro de outra, ou já tem subcategorias, não muda de papel. */
    private void checkParent(UUID userId, UUID id, UUID parentId, CategoryType type) {
        if (parentId == null) {
            return;
        }
        if (!exists("id = ? AND user_id = ? AND type = ? AND parent_id IS NULL AND archived_at IS NULL AND id <> ?",
                parentId, userId, type.name(), id)) {
            throw refused("INVALID_PARENT", "Escolha uma categoria ativa, do mesmo tipo, que não seja subcategoria.");
        }
        // Inclui as arquivadas: elas também ficariam em um terceiro nível.
        if (exists("parent_id = ? AND user_id = ?", id, userId)) {
            throw refused("INVALID_PARENT", "Uma categoria que tem subcategorias não pode ficar dentro de outra.");
        }
    }

    private void save(String sql, Object... values) {
        try {
            jdbc.sql(sql).params(values).update();
        } catch (DuplicateKeyException duplicate) {
            throw new ApiException(HttpStatus.CONFLICT, "CATEGORY_NAME_TAKEN",
                    "Já existe uma categoria ativa com este nome no mesmo lugar.");
        }
    }

    private boolean exists(String condition, Object... values) {
        return jdbc.sql("SELECT EXISTS (SELECT FROM categories WHERE " + condition + ")").params(values)
                .query(Boolean.class).single();
    }

    private CategoryResponse find(UUID userId, UUID id) {
        return jdbc.sql(SELECT + "WHERE user_id = ? AND id = ?").params(userId, id).query(CategoryResponse.class)
                .optional().orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND",
                        "Categoria não encontrada."));
    }

    private static ApiException refused(String code, String detail) {
        return new ApiException(HttpStatus.UNPROCESSABLE_CONTENT, code, detail);
    }
}
