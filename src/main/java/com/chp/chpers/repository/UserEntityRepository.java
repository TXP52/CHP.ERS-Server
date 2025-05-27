package com.chp.chpers.repository;

import com.chp.chpers.entity.UserEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UserEntityRepository extends JpaRepository<UserEntity, Integer> {

    Optional<UserEntity> findOneByUsername(String username);

    Optional<UserEntity> findByUsername(String username);

    Optional<UserEntity> findByEmail(String email);

    @Query("SELECT u FROM UserEntity u LEFT JOIN FETCH u.userInfo WHERE u.email = :email")
    Optional<UserEntity> findByEmailWithUserInfo(@Param("email") String email);

    @Query("SELECT u FROM UserEntity u LEFT JOIN FETCH u.userInfo WHERE u.id = :id")
    Optional<UserEntity> findByIdWithUserInfo(@Param("id") Integer id);

    @Query("SELECT u FROM UserEntity u LEFT JOIN FETCH u.userInfo WHERE u.username = :username")
    Optional<UserEntity> findByUsernameWithUserInfo(@Param("username") String username);




//    Optional<UserEntity> findByMobile(String mobile);
//    @Query("SELECT u.status FROM UserEntity u WHERE u.id = :id")
//    int getStatusById(@Param("id") Long id);


    Optional<UserEntity> findById(Long userId);

    @Query("SELECT CASE WHEN COUNT(u) > 0 THEN true ELSE false END FROM UserEntity u " +
            "JOIN u.userPermissions up JOIN up.permission p " +
            "WHERE u.email = :email AND p.name = :permName")
    boolean hasDirectPermission(@Param("email") String email, @Param("permName") String permName);

    @Query("SELECT CASE WHEN COUNT(u) > 0 THEN true ELSE false END FROM UserEntity u " +
            "JOIN u.roles r JOIN r.permissions p " +
            "WHERE u.email = :email AND p.name = :permName")
    boolean hasRolePermission(@Param("email") String email, @Param("permName") String permName);

    @Query("SELECT CASE WHEN COUNT(u) > 0 THEN true ELSE false END FROM UserEntity u " +
            "JOIN u.userPermissions up JOIN up.permission p " +
            "WHERE u.email = :email AND p.name = :permName")
    boolean hasDenialPermission(@Param("email") String email, @Param("permName") String permName);


}