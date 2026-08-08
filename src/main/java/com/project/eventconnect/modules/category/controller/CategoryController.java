package com.project.eventconnect.modules.category.controller;

import com.project.eventconnect.modules.category.dto.request.CategoryRequest;
import com.project.eventconnect.modules.category.dto.request.UpdateCategoryRequest;
import com.project.eventconnect.modules.category.dto.response.CategoryResponse;
import com.project.eventconnect.modules.category.service.CategoryService;
import com.project.eventconnect.shared.resource.ApiResponse;
import com.project.eventconnect.shared.resource.PageModel;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;


@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/category")
public class CategoryController {

    private final CategoryService categoryService;

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<CategoryResponse> createCategory(
            @Valid @RequestPart("data") CategoryRequest request,
            @RequestPart("categoryImage") MultipartFile categoryImage
    ) {
        CategoryResponse response = categoryService.createCategory(request, categoryImage);
        return ApiResponse.success(response);
    }

    @GetMapping("/get-all")
    @ResponseStatus(HttpStatus.OK)
    public ApiResponse<PageModel<CategoryResponse>> getAllCategories(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) int size) {
        return ApiResponse.success(categoryService.getAllCategories(page, size));
    }

    @GetMapping("/categories/{categoryId}")
    @ResponseStatus(HttpStatus.OK)
    public ApiResponse<CategoryResponse> getCategoryById(@PathVariable Long categoryId) {
        return ApiResponse.success(categoryService.getCategoryById(categoryId));
    }

    @PutMapping("/categories/{categoryId}")
    @ResponseStatus(HttpStatus.OK)
    public ApiResponse<CategoryResponse> updateCategoryById(
            @PathVariable Long categoryId,
            @RequestBody @Valid UpdateCategoryRequest request) {
        return ApiResponse.success(categoryService.updateCategoryById(categoryId, request));
    }

    @DeleteMapping("/categories/{categoryId}")
    @ResponseStatus(HttpStatus.OK)
    public ApiResponse<Void> deleteCategoryById(@PathVariable Long categoryId) {
        categoryService.deleteCategoryById(categoryId);
        return ApiResponse.success(null);
    }
}