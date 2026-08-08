package com.project.eventconnect.modules.category.service;

import com.project.eventconnect.modules.category.dto.request.CategoryRequest;
import com.project.eventconnect.modules.category.dto.request.UpdateCategoryRequest;
import com.project.eventconnect.modules.category.dto.response.CategoryResponse;
import com.project.eventconnect.shared.resource.PageModel;
import org.springframework.web.multipart.MultipartFile;

public interface CategoryService {

    CategoryResponse createCategory(CategoryRequest request , MultipartFile categoryImage);

    PageModel<CategoryResponse> getAllCategories(int page, int size);

    CategoryResponse getCategoryById(Long categoryId);

    CategoryResponse updateCategoryById(Long categoryId, UpdateCategoryRequest request);

    void deleteCategoryById(Long categoryId);
}