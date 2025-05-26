package com.chp.chpers.repository;

import com.chp.chpers.entity.UserEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<UserEntity, Long> {

    Optional<UserEntity> findOneByUsername(String username);

    Optional<UserEntity> findByUsername(String username);

    Optional<UserEntity> findByEmail(String email);

//    Optional<UserEntity> findByMobile(String mobile);
//    @Query("SELECT u.status FROM UserEntity u WHERE u.id = :id")
//    int getStatusById(@Param("id") Long id);


    Optional<UserEntity> findById(Long userId);

}