package com.chp.chpers.repository;

import com.chp.chpers.entity.UserSkillEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface UserSkillRepository extends JpaRepository<UserSkillEntity, Integer> {
    List<UserSkillEntity> findByUser_Id(Integer userId);
    UserSkillEntity findByUser_IdAndSkill_Id(Integer userId, Integer skillId);
}
