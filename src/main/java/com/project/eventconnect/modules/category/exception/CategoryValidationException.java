package com.project.eventconnect.modules.category.exception;

public class CategoryValidationException extends RuntimeException {

    public CategoryValidationException(String message) {
        super("Category Validation Failed: " + message);
    }
}