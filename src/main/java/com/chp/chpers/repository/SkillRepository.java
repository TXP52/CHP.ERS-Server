package com.chp.chpers.repository;

import com.chp.chpers.entity.SkillEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SkillRepository extends JpaRepository<SkillEntity, Integer> {
    // List những skill chưa bị xóa, kèm tìm kiếm theo “tên chứa”
    Page<SkillEntity> findByIsDeletedFalseAndNameContainingIgnoreCase(String name, Pageable pageable);


}
