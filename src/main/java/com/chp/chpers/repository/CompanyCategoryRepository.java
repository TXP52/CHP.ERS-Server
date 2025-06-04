package com.chp.chpers.repository;
import com.chp.chpers.entity.CompanyCategoryEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CompanyCategoryRepository extends JpaRepository<CompanyCategoryEntity, Integer> {
    // Lấy danh sách các company category chưa bị xóa
    List<CompanyCategoryEntity> findByIsDeletedFalse();

    // Lấy danh sách các company category chưa bị xóa, có phân trang và tìm kiếm theo tên
    Page<CompanyCategoryEntity> findByIsDeletedFalseAndCompanyNameContainingIgnoreCase(String companyName, Pageable pageable);
}