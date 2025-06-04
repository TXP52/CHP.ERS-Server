package com.chp.chpers.repository;

import com.chp.chpers.entity.PastProjectEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PastProjectRepository extends JpaRepository<PastProjectEntity, Integer> {
    Page<PastProjectEntity> findByUser_IdAndIsDeletedFalse(Integer userId, Pageable pageable);
}
