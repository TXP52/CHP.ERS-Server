package com.chp.chpers.repository;

import com.chp.chpers.entity.ExperienceEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ExperienceRepository extends JpaRepository<ExperienceEntity, Integer> {
    // List theo userSkill, chỉ isDeleted=false
    Page<ExperienceEntity> findByUserSkill_IdAndIsDeletedFalse(
            Integer userSkillId, Pageable pageable);

    // List theo user (bất kể userSkill), chỉ isDeleted=false
    Page<ExperienceEntity> findByUserSkill_User_IdAndIsDeletedFalse(
            Integer userId, Pageable pageable);
}
