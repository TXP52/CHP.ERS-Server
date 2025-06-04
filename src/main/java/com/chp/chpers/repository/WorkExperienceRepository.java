package com.chp.chpers.repository;

import com.chp.chpers.entity.WorkExperienceEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface WorkExperienceRepository extends JpaRepository<WorkExperienceEntity, Integer> {

    // Tìm kinh nghiệm làm việc của một user, chưa bị xóa, có phân trang
    Page<WorkExperienceEntity> findByUser_IdAndIsDeletedFalse(Integer userId, Pageable pageable);

    // Optional: Tìm kinh nghiệm làm việc của một user tại một company category (để check duplicate nếu cần)
    // List<WorkExperienceEntity> findByUser_IdAndCompanyCategory_IdAndIsDeletedFalse(Integer userId, Integer companyCategoryId);
}