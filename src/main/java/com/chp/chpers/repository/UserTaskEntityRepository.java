package com.chp.chpers.repository;

import com.chp.chpers.entity.UserTaskEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserTaskEntityRepository extends JpaRepository<UserTaskEntity, Integer> {
}