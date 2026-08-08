package com.project.eventconnect.modules.category.exception;

public class CategoryNotFoundException extends RuntimeException {

    public CategoryNotFoundException(Long categoryId) {
        super("Category not found with categoryId=" + categoryId);
    }

    public CategoryNotFoundException(String message) {
        super(message);
    }
}

