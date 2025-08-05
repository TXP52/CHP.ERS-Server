package com.chp.chpers.repository;

import com.chp.chpers.entity.CompanyEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CompanyRepository extends JpaRepository<CompanyEntity, Integer> {
    // Lấy tất cả công ty chưa xóa
    List<CompanyEntity> findByIsDeletedFalse();

    // Lấy company theo id & chưa xóa
    CompanyEntity findByIdAndIsDeletedFalse(Integer id);

    // Kiểm tra xem company có tồn tại theo mã số thuế và chưa xóa
    boolean existsByTaxCodeAndIsDeletedFalse(String taxCode);

    // Lấy company theo mã số thuế và chưa xóa
    Optional<CompanyEntity> findByTaxCodeAndIsDeletedFalse(String taxCode);
}