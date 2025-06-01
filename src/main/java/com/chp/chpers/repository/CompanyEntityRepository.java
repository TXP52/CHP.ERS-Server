package com.chp.chpers.repository;

import com.chp.chpers.entity.CompanyEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CompanyEntityRepository extends JpaRepository<CompanyEntity, Integer> {
    // Lấy tất cả công ty chưa xóa
    List<CompanyEntity> findByIsDeletedFalse();

    // Lấy company theo id & chưa xóa
    CompanyEntity findByIdAndIsDeletedFalse(Integer id);
}