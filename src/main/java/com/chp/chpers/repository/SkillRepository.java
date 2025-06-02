package com.chp.chpers.repository;

import com.chp.chpers.entity.SkillEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface SkillRepository extends JpaRepository<SkillEntity, Integer> {
    // tìm skill theo name nếu cần
    SkillEntity findByName(String name);
}
