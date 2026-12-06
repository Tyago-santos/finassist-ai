package com.finassist.category;

import com.finassist.shared.exception.ApiException;
import com.finassist.shared.security.CurrentUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class CategoryService {

    private final CategoryRepository categoryRepository;
    private final CurrentUser currentUser;

    public CategoryService(CategoryRepository categoryRepository, CurrentUser currentUser) {
        this.categoryRepository = categoryRepository;
        this.currentUser = currentUser;
    }

    @Transactional(readOnly = true)
    public List<CategoryResponse> list(boolean includeArchived) {
        List<Category> categories = includeArchived
                ? categoryRepository.findAllVisible(currentUser.id())
                : categoryRepository.findAvailable(currentUser.id());
        return categories.stream().map(CategoryResponse::from).toList();
    }

    @Transactional
    public CategoryResponse create(CategoryRequest request) {
        UUID userId = currentUser.id();
        if (categoryRepository.existsByUserIdAndNameIgnoreCaseAndTypeAndArchivedFalse(
                userId, request.name(), request.type())) {
            throw ApiException.conflict("Já existe uma categoria com este nome e tipo.");
        }
        Category category = new Category();
        category.setUserId(userId);
        apply(category, request);
        return CategoryResponse.from(categoryRepository.save(category));
    }

    @Transactional
    public CategoryResponse update(UUID id, CategoryRequest request) {
        Category category = findCustom(id);
        apply(category, request);
        return CategoryResponse.from(categoryRepository.save(category));
    }

    @Transactional
    public void archive(UUID id, boolean archived) {
        Category category = findCustom(id);
        category.setArchived(archived);
        categoryRepository.save(category);
    }

    public Category findAvailable(UUID id) {
        return categoryRepository.findAvailableById(id, currentUser.id())
                .orElseThrow(() -> ApiException.notFound("Categoria não encontrada."));
    }

    private Category findCustom(UUID id) {
        Category category = findAvailable(id);
        if (category.isSystem()) {
            throw ApiException.badRequest("Categorias padrão do sistema não podem ser alteradas.");
        }
        return category;
    }

    private void apply(Category category, CategoryRequest request) {
        category.setName(request.name().trim());
        category.setType(request.type());
        category.setColor(request.color() == null || request.color().isBlank() ? "#48d890" : request.color());
        category.setIcon(request.icon());
        category.setEssential(request.essential());
    }
}
