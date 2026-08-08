package com.project.eventconnect.modules.category.dto.response;

import com.project.eventconnect.modules.category.enums.CategoryStatus;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.io.Serializable;
import java.time.LocalDateTime;

@Getter
@AllArgsConstructor
public class CategoryResponse implements Serializable {

    private Long id;

    private String name;

    private String slug;

    private String categoryImg;

    private Integer displayOrder;

    private CategoryStatus status;

    private Boolean isFeatured;

    private LocalDateTime createdAt;

    private LocalDateTime modifiedAt;
}