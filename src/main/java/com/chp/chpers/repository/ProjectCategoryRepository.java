package com.chp.chpers.repository;
import com.chp.chpers.entity.ProjectCategoryEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ProjectCategoryRepository extends JpaRepository<ProjectCategoryEntity, Integer> {
    // Lấy danh sách các project category chưa bị xóa
    List<ProjectCategoryEntity> findByIsDeletedFalse();

    // Lấy danh sách các project category chưa bị xóa, có phân trang và tìm kiếm theo tên
    Page<ProjectCategoryEntity> findByIsDeletedFalseAndProjectNameContainingIgnoreCase(String projectName, Pageable pageable);

    @Query("SELECT DISTINCT p.projectType FROM ProjectCategoryEntity p WHERE p.projectType IS NOT NULL AND p.projectType <> '' ORDER BY p.projectType")
    List<String> findDistinctProjectTypes();

    @Query("SELECT DISTINCT p.constructionLevel FROM ProjectCategoryEntity p WHERE p.constructionLevel IS NOT NULL ORDER BY p.constructionLevel")
    List<Integer> findDistinctConstructionLevels();
}