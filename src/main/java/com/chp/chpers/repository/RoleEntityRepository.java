package com.chp.chpers.repository;

import com.chp.chpers.common.constant.OpEnum;
import com.chp.chpers.entity.RoleEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;


import java.util.List;
import java.util.Optional;

public interface RoleEntityRepository extends JpaRepository<RoleEntity, Integer> {
    Optional<RoleEntity> findByName(String name);

    @Query("""
        SELECT CASE WHEN COUNT(p) > 0 THEN true ELSE false END
        FROM RoleEntity r
        JOIN r.users u
        JOIN r.permissions p
        WHERE u.id             = :uid
          AND p.resource.code  = :res
          AND p.operation      = :op
    """)
    boolean existsPermissionOfUserRole(
            @Param("uid") Integer uid,
            @Param("res") String resource,
            @Param("op")  OpEnum operation
    );

    List<RoleEntity> findByIsDeletedFalse();


}