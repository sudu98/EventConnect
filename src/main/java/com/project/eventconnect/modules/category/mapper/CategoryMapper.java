package com.project.eventconnect.modules.category.mapper;

import com.project.eventconnect.modules.category.dto.request.CategoryRequest;
import com.project.eventconnect.modules.category.dto.request.UpdateCategoryRequest;
import com.project.eventconnect.modules.category.dto.response.CategoryResponse;
import com.project.eventconnect.modules.category.entity.Category;
import org.mapstruct.*;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface CategoryMapper {

    CategoryResponse toDto(Category category);

    @Mapping(target = "categoryImg", ignore = true)
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "version", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "modifiedAt", ignore = true)
    Category toEntity(CategoryRequest request);

    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "version", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "modifiedAt", ignore = true)
    void partialUpdateEntityFromDto(UpdateCategoryRequest dto, @MappingTarget Category entity);
}