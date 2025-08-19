package com.chp.chpers.repository;
import com.chp.chpers.entity.CompanyCategoryEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CompanyCategoryRepository extends JpaRepository<CompanyCategoryEntity, Integer> {
    // Lấy danh sách các company category chưa bị xóa
    List<CompanyCategoryEntity> findByIsDeletedFalse();

    // Lấy danh sách các company category chưa bị xóa, có phân trang và tìm kiếm theo tên
    Page<CompanyCategoryEntity> findByIsDeletedFalseAndCompanyNameContainingIgnoreCase(String companyName, Pageable pageable);

    /**
     * TÌM KIẾM MỚI: Tìm một CompanyCategory theo tên chính xác, không phân biệt hoa thường.
     * @param companyName Tên công ty cần tìm.
     * @return Optional chứa entity nếu tìm thấy.
     */
    Optional<CompanyCategoryEntity> findByCompanyNameIgnoreCaseAndIsDeletedFalse(String companyName);

    /**
     * TÌM KIẾM MỚI: Tìm một CompanyCategory theo tên, bỏ qua trạng thái isDeleted.
     * Dùng để kiểm tra khi tạo mới, cho phép khôi phục bản ghi đã xóa.
     * @param companyName Tên công ty cần tìm.
     * @return Optional chứa entity nếu tìm thấy.
     */
    Optional<CompanyCategoryEntity> findByCompanyNameIgnoreCase(String companyName);
}