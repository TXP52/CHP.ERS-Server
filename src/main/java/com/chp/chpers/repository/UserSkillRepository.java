package com.chp.chpers.repository;

import com.chp.chpers.entity.UserSkillEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserSkillRepository extends JpaRepository<UserSkillEntity, Integer> {
    // List của một user (chưa xóa) + search theo skillName
    Page<UserSkillEntity> findByUser_IdAndIsDeletedFalseAndSkill_NameContainingIgnoreCase(
            Integer userId, String skillName, Pageable pageable);

    // Kiểm tra duy nhất user sở hữu skill đó
    Optional<UserSkillEntity> findByUser_IdAndSkill_Id(Integer userId, Integer skillId);

    boolean existsBySkill_IdAndIsDeletedFalse(Integer skillId);

}
