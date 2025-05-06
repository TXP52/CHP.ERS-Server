package com.chp.chpers.repository;

import com.chp.chpers.entity.UserRoleEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRoleEntityRepository extends JpaRepository<UserRoleEntity, Integer> {
}