package com.project.eventconnect.modules.category.dto.request;


import com.project.eventconnect.modules.category.enums.CategoryStatus;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.Serializable;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class UpdateCategoryRequest implements Serializable {

    @Size(max = 100, message = "Category name must be at most 100 characters")
    private String name;

    private String categoryImg;

    @Size(max = 120, message = "Category slug must be at most 120 characters")
    @Pattern(regexp = "^[a-z0-9-]*$", message = "Slug can contain lowercase letters, numbers, and hyphens only")
    private String slug;

    @Min(value = 0, message = "Display order cannot be negative")
    private Integer displayOrder;

    private CategoryStatus status;

    private Boolean isFeatured;
}
