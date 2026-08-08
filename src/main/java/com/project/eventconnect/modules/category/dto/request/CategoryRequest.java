package com.project.eventconnect.modules.category.dto.request;


import com.project.eventconnect.modules.category.enums.CategoryStatus;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.Serializable;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class CategoryRequest implements Serializable {

    @NotBlank(message = "Category name is required")
    @Size(max = 100, message = "Category name must be at most 100 characters")
    private String name;


    @Size(max = 120, message = "Category slug must be at most 120 characters")
    @Pattern(regexp = "^[a-z0-9-]*$", message = "Slug can contain lowercase letters, numbers, and hyphens only")
    private String slug;

    @NotNull(message = "Display order is required")
    @Min(value = 0, message = "Display order cannot be negative")
    private Integer displayOrder;

    @NotNull(message = "Status is required")
    private CategoryStatus status;

    @NotNull(message = "isFeatured is required")
    private Boolean isFeatured;
}