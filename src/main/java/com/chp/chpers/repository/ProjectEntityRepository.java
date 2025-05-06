package com.chp.chpers.repository;

import com.chp.chpers.entity.ProjectEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProjectEntityRepository extends JpaRepository<ProjectEntity, Integer> {
}