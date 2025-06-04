package com.chp.chpers.repository;
import com.chp.chpers.entity.ProjectCategoryEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ProjectCategoryRepository extends JpaRepository<ProjectCategoryEntity, Integer> {
    // Lấy danh sách các project category chưa bị xóa
    List<ProjectCategoryEntity> findByIsDeletedFalse();

    // Lấy danh sách các project category chưa bị xóa, có phân trang và tìm kiếm theo tên
    Page<ProjectCategoryEntity> findByIsDeletedFalseAndProjectNameContainingIgnoreCase(String projectName, Pageable pageable);
}