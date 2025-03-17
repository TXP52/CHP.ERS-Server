package com.chp.chpers.repository;

import com.chp.chpers.entity.UserDetailEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserDetailRepository extends JpaRepository<UserDetailEntity, Long> {
    Optional<UserDetailEntity> findByUserId(Long userId);
}
