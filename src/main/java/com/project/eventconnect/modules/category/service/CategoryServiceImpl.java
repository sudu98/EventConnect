package com.project.eventconnect.modules.category.service;

import com.project.eventconnect.modules.category.dto.request.CategoryRequest;
import com.project.eventconnect.modules.category.dto.request.UpdateCategoryRequest;
import com.project.eventconnect.modules.category.dto.response.CategoryResponse;
import com.project.eventconnect.modules.category.entity.Category;
import com.project.eventconnect.modules.category.exception.CategoryAlreadyExistsException;
import com.project.eventconnect.modules.category.exception.CategoryNotFoundException;
import com.project.eventconnect.modules.category.exception.CategoryValidationException;
import com.project.eventconnect.modules.category.mapper.CategoryMapper;
import com.project.eventconnect.modules.category.repository.CategoryRepository;
import com.project.eventconnect.shared.resource.PageModel;
import com.project.eventconnect.shared.service.ImageStorageService;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.util.Objects;

@Service
@Slf4j
@RequiredArgsConstructor
public class CategoryServiceImpl implements CategoryService {

    private static final String TEMP_CATEGORY_IMAGE = "pending";

    private final CategoryRepository categoryRepository;
    private final CategoryMapper categoryMapper;
    private final ImageStorageService imageStorageService;

    @Override
    @Transactional
    public CategoryResponse createCategory(CategoryRequest request, MultipartFile categoryImage) {
        if (categoryImage == null || categoryImage.isEmpty()) {
            throw new CategoryValidationException("Category image is required");
        }

        String normalizedName = request.getName().trim();
        String normalizedSlug = resolveSlug(request.getSlug(), normalizedName);

        if (categoryRepository.existsByNameIgnoreCase(normalizedName)) {
            log.error("Category creation failed. Duplicate name detected: {}", normalizedName);
            throw new CategoryAlreadyExistsException("name", normalizedName);
        }

        if (categoryRepository.existsBySlugIgnoreCase(normalizedSlug)) {
            log.error("Category creation failed. Duplicate slug detected: {}", normalizedSlug);
            throw new CategoryAlreadyExistsException("slug", normalizedSlug);
        }

        Category category = categoryMapper.toEntity(request);
        category.setName(normalizedName);
        category.setSlug(normalizedSlug);
        category.setCategoryImg(TEMP_CATEGORY_IMAGE);

        Category savedCategory = categoryRepository.save(category);
        String objectName = imageStorageService.uploadCategoryImage(savedCategory.getId(), categoryImage);
        savedCategory.setCategoryImg(objectName);
        log.info("Category created. name = {}, slug = {}", request.getName(), request.getSlug());

        return categoryMapper.toDto(savedCategory);
    }

    @Override
    public PageModel<CategoryResponse> getAllCategories(int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, "displayOrder"));
        Page<Category> categoryPage = categoryRepository.findAll(pageable);
        Page<CategoryResponse> pageResult = categoryPage.map(categoryMapper::toDto);
        return PageModel.from(pageResult);
    }

    @Override
    public CategoryResponse getCategoryById(Long categoryId) {
        Category category = categoryRepository.findById(categoryId)
                .orElseThrow(() -> {
                    log.error("Category not found. id ={}", categoryId);
                    return new CategoryNotFoundException(categoryId);
                });
        return categoryMapper.toDto(category);
    }

    @Override
    @Transactional
    public CategoryResponse updateCategoryById(Long categoryId, UpdateCategoryRequest request) {
        Category existingCategory = categoryRepository.findById(categoryId)
                .orElseThrow(() ->
                {
                    log.error("category not found, id ={}", categoryId);
                    return new CategoryNotFoundException(categoryId);
                });

        String nextName = request.getName() != null ? request.getName().trim() : existingCategory.getName();
        String nextSlug = request.getSlug() != null
                ? resolveSlug(request.getSlug(), nextName)
                : existingCategory.getSlug();

        validateHasChanges(existingCategory, request, nextName, nextSlug);

        if (!existingCategory.getName().equalsIgnoreCase(nextName)
                && categoryRepository.existsByNameIgnoreCase(nextName)) {
            log.error("Category already exits with name = {}", request.getName());
            throw new CategoryAlreadyExistsException("name", nextName);
        }

        if (!existingCategory.getSlug().equalsIgnoreCase(nextSlug)
                && categoryRepository.existsBySlugIgnoreCase(nextSlug)) {
            log.error("Category already exits with slug = {}", request.getSlug());
            throw new CategoryAlreadyExistsException("slug", nextSlug);
        }

        categoryMapper.partialUpdateEntityFromDto(request, existingCategory);
        existingCategory.setName(nextName);
        existingCategory.setSlug(nextSlug);

        Category updatedCategory = categoryRepository.save(existingCategory);
        return categoryMapper.toDto(updatedCategory);
    }

    @Override
    @Transactional
    public void deleteCategoryById(Long categoryId) {
        Category category = categoryRepository.findById(categoryId)
                .orElseThrow(() -> {
                    log.error(" not found. id ={}", categoryId);
                    return new CategoryNotFoundException(categoryId);
                });
        categoryRepository.delete(category);
    }

    private void validateHasChanges(Category existingCategory, UpdateCategoryRequest request, String nextName, String nextSlug) {
        boolean hasChanges = !existingCategory.getName().equals(nextName);

        if (!existingCategory.getSlug().equals(nextSlug)) {
            hasChanges = true;
        }

        if (request.getDisplayOrder() != null && !Objects.equals(request.getDisplayOrder(), existingCategory.getDisplayOrder())) {
            hasChanges = true;
        }

        if (request.getStatus() != null && request.getStatus() != existingCategory.getStatus()) {
            hasChanges = true;
        }

        if (request.getIsFeatured() != null && !Objects.equals(request.getIsFeatured(), existingCategory.getIsFeatured())) {
            hasChanges = true;
        }

        if (!hasChanges) {
            log.error("No changes detected from request.");
            throw new CategoryValidationException("No changes detected. Please provide field with different data.");
        }
    }

    private String resolveSlug(String slug, String name) {
        if (slug != null && !slug.isBlank()) {
            return normalizeSlug(slug);
        }
        return normalizeSlug(name);
    }

    private String normalizeSlug(String value) {
        String normalized = value.trim().toLowerCase()
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("(^-+|-+$)", "")
                .replaceAll("-+", "-");

        if (normalized.isBlank()) {
            log.error("Category slug cannot be empty after normalization");
            throw new CategoryValidationException("Category slug cannot be empty after normalization.");
        }

        return normalized;
    }
}