package com.chp.chpers.repository;

import com.chp.chpers.entity.ProjectParticipationEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ProjectParticipationRepository extends JpaRepository<ProjectParticipationEntity, Integer> {

    Page<ProjectParticipationEntity> findByUser_IdAndIsDeletedFalse(Integer userId, Pageable pageable);
}