package com.project.eventconnect.modules.category.exception;

public class CategoryAlreadyExistsException extends RuntimeException {

    public CategoryAlreadyExistsException(String field, String value) {
        super("Category already exists with " + field + "=" + value);
    }
}
