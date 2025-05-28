package com.chp.chpers.repository;

import com.chp.chpers.common.constant.OpEnum;
import com.chp.chpers.entity.PermissionEntity;
import org.springframework.data.repository.query.Param;
import jakarta.validation.constraints.NotBlank;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;

public interface PermissionEntityRepository extends JpaRepository<PermissionEntity, Integer> {

    Optional<Object> findByName(@NotBlank String name);

    @Query("""
        SELECT CASE WHEN COUNT(up) > 0 THEN true ELSE false END
        FROM PermissionEntity p
        JOIN p.userPermissions up
        WHERE up.user.id         = :uid
          AND p.resource.code    = :res
          AND p.operation        = :op
    """)
    boolean existsByUser(@Param("uid") Integer userId,
                         @Param("res") String resource,
                         @Param("op")  OpEnum operation);

    @Query("""
    SELECT 1 FROM PermissionEntity p
    WHERE p.resource.code = :res
      AND p.operation = :op
    """)
    boolean existsByResourceAndOp(@Param("res") String resource,
                                  @Param("op")  OpEnum operation);
}