package com.chp.chpers.repository;

import com.chp.chpers.entity.WorkExperienceEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface WorkExperienceRepository extends JpaRepository<WorkExperienceEntity, Integer> {

    Page<WorkExperienceEntity> findByUser_IdAndIsDeletedFalse(Integer userId, Pageable pageable);

    boolean existsByCompanyCategory_IdAndIsDeletedFalse(Integer companyCategoryId);


}