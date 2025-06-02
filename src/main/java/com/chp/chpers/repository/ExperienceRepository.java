package com.chp.chpers.repository;

import com.chp.chpers.entity.ExperienceEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ExperienceRepository extends JpaRepository<ExperienceEntity, Integer> {
    List<ExperienceEntity> findByUserSkill_Id(Integer userSkillId);
    // nếu muốn list toàn bộ experience của user:
    List<ExperienceEntity> findByUserSkill_User_Id(Integer userId);
}
