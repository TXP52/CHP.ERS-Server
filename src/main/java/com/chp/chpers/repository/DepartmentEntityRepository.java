package com.chp.chpers.repository;

import com.chp.chpers.entity.DepartmentEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DepartmentEntityRepository extends JpaRepository<DepartmentEntity, Integer> {
}