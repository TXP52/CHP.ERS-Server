package com.chp.chpers.repository;

import com.chp.chpers.entity.ProjectEntity;
import com.chp.chpers.entity.ProjectPermissionEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProjectPermissionRepository extends JpaRepository<ProjectPermissionEntity, Integer> {
}
