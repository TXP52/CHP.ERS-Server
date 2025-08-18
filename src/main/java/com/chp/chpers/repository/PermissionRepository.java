package com.chp.chpers.repository;

import com.chp.chpers.common.constant.OpEnum;
import com.chp.chpers.entity.PermissionEntity;
import com.chp.chpers.entity.RoleEntity;
import com.chp.chpers.entity.UserPermissionEntity;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.repository.query.Param;
import jakarta.validation.constraints.NotBlank;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.*;

public interface PermissionRepository
        extends JpaRepository<PermissionEntity, Integer>,
        JpaSpecificationExecutor<PermissionEntity> {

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

    @Deprecated
    @Query("""
        SELECT DISTINCT p FROM PermissionEntity p
        LEFT JOIN p.roles r
        LEFT JOIN r.users u1
        LEFT JOIN p.userPermissions up
        LEFT JOIN up.user u2
        WHERE u1.id = :userId OR u2.id = :userId
        """)
    List<PermissionEntity> findAllByUserId(@Param("userId") Integer userId);

    /**
     * Tìm permissions của user qua roles
     */
    @Query("""
    SELECT DISTINCT p FROM PermissionEntity p
    INNER JOIN p.roles r
    INNER JOIN r.users u
    WHERE u.id = :userId
      AND r.isDeleted = false
""")
    List<PermissionEntity> findAllByUserIdThroughRoles(@Param("userId") Integer userId);


    /**
     * Tìm permissions trực tiếp của user (có thể có expiration)
     */
    @Query("""
        SELECT up FROM UserPermissionEntity up
        INNER JOIN FETCH up.permission p
        INNER JOIN FETCH p.resource
        WHERE up.user.id = :userId
            AND (up.expiresAt > CURRENT_TIMESTAMP)
        """)
    List<UserPermissionEntity> findAllDirectByUserId(@Param("userId") Integer userId);
    @Query("""
    SELECT DISTINCT p FROM PermissionEntity p
    JOIN p.roles r
    JOIN r.users u
    WHERE u.id = :userId AND r.isDeleted = false
""")
    List<PermissionEntity> findPermissionsFromRolesByUserId(@Param("userId") Integer userId);

    @Query("""
    SELECT DISTINCT p FROM PermissionEntity p
    JOIN p.userPermissions up
    WHERE up.user.id = :userId
      AND (up.expiresAt IS NULL OR up.expiresAt > CURRENT_TIMESTAMP)
""")
    List<PermissionEntity> findDirectPermissionsByUserId(@Param("userId") Integer userId);

    default List<PermissionEntity> findAllEffectivePermissionsByUserId(Integer userId) {
        Set<PermissionEntity> effectivePermissions = new HashSet<>();
        effectivePermissions.addAll(findPermissionsFromRolesByUserId(userId));
        effectivePermissions.addAll(findDirectPermissionsByUserId(userId));
        return new ArrayList<>(effectivePermissions);
    }

    /**
     * Tìm permission theo resource và operation
     */
    @Query("""
        SELECT p FROM PermissionEntity p
        INNER JOIN p.resource r
        WHERE r.code = :resourceCode AND p.operation = :operation
        """)
    Optional<PermissionEntity> findByResourceCodeAndOperation(@Param("resourceCode") String resourceCode,
                                                    @Param("operation") com.chp.chpers.common.constant.OpEnum operation);


    @Query("""
        SELECT p FROM PermissionEntity p
        INNER JOIN p.resource r
        WHERE r.id = :resourceId AND p.operation = :operation
        """)
    Optional<PermissionEntity> findByResourceIdAndOperation(@Param("resourceId") Integer resourceId,
                                                              @Param("operation") com.chp.chpers.common.constant.OpEnum operation);


    boolean existsByName(String name);

    @Query("""
        SELECT r FROM RoleEntity r
        JOIN r.permissions p
        WHERE p.resource.code = :resourceCode AND p.operation = :operation
    """)
    Set<RoleEntity> findRolesByPermission(@Param("resourceCode") String resourceCode, @Param("operation") OpEnum operation);

    /**
     * [TỐI ƯU] Tìm tất cả các quyền thuộc một vai trò cụ thể.
     * Sử dụng JOIN FETCH để tải thông tin ResourceEntity liên quan trong cùng một truy vấn.
     */
    @Query("SELECT p FROM PermissionEntity p JOIN FETCH p.resource WHERE :roleId IN (SELECT r.id FROM p.roles r)")
    List<PermissionEntity> findAllByRoleId(@Param("roleId") Integer roleId);
}