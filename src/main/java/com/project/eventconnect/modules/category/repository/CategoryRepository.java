package com.project.eventconnect.modules.category.repository;


import com.project.eventconnect.modules.category.entity.Category;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface CategoryRepository extends JpaRepository<Category, Long> {

    boolean existsByNameIgnoreCase(String name);

    boolean existsBySlugIgnoreCase(String slug);

    @Query("SELECT COUNT(c) FROM Category c")
    long totalCategories();

}

