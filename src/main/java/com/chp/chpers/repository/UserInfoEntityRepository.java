package com.chp.chpers.repository;

import com.chp.chpers.entity.UserEntity;
import com.chp.chpers.entity.UserInfoEntity;
import org.springframework.data.jpa.repository.JpaRepository;



public interface UserInfoEntityRepository extends JpaRepository<UserInfoEntity, UserEntity> {
}