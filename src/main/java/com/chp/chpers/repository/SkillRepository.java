package com.chp.chpers.repository;

import com.chp.chpers.entity.SkillEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor; // Thêm nếu cần query động
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.Set;

public interface SkillRepository extends JpaRepository<SkillEntity, Integer>, JpaSpecificationExecutor<SkillEntity> {
    Page<SkillEntity> findByIsDeletedFalseAndNameContainingIgnoreCase(String name, Pageable pageable);
    Optional<SkillEntity> findByNameIgnoreCaseAndIsDeletedFalse(String name);
    List<SkillEntity> findByIdInAndIsDeletedFalse(Set<Integer> ids);

    Optional<SkillEntity> findByNameIgnoreCase(String name);
}