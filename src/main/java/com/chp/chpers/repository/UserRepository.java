package com.chp.chpers.repository;

import com.chp.chpers.entity.RoleEntity;
import com.chp.chpers.entity.UserEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.Set;

@Repository
public interface UserRepository extends JpaRepository<UserEntity, Integer>, JpaSpecificationExecutor<UserEntity> {

    /**
     * Đếm tất cả các mục chưa được xác minh (trạng thái PENDING) cho một người dùng cụ thể.
     * @param userId ID của người dùng.
     * @return Một mảng Object chứa số lượng: [certificates, skills, workExperiences, projectParticipations].
     */
    @Query(value = """
        SELECT
            (SELECT COUNT(*) FROM certificates c WHERE c.user_id = :userId AND c.is_deleted = false AND c.verification_status = 'PENDING'),
            (SELECT COUNT(*) FROM user_skills us WHERE us.user_id = :userId AND us.is_deleted = false AND us.verification_status = 'PENDING'),
            (SELECT COUNT(*) FROM work_experiences we WHERE we.user_id = :userId AND we.is_deleted = false AND we.verification_status = 'PENDING'),
            (SELECT COUNT(*) FROM project_participations pp WHERE pp.user_id = :userId AND pp.is_deleted = false AND pp.verification_status = 'PENDING')
    """, nativeQuery = true)
    Object[] countAllUnverifiedEntitiesByUserId(@Param("userId") Integer userId);

    Optional<UserEntity> findOneByUsername(String username);

    Optional<UserEntity> findByUsername(String username);

    Optional<UserEntity> findByEmail(String email);

    @Query("SELECT u FROM UserEntity u LEFT JOIN FETCH u.userInfo WHERE u.email = :email AND u.googleId = :googleId")
    Optional<UserEntity> findByEmailAndGoogleIdWithUserInfo(@Param("email") String email, @Param("googleId") String googleId);

    @Query("SELECT u FROM UserEntity u LEFT JOIN FETCH u.userInfo WHERE u.id = :id")
    Optional<UserEntity> findByIdWithUserInfo(@Param("id") Integer id);

    @Query("SELECT u FROM UserEntity u LEFT JOIN FETCH u.userInfo WHERE u.username = :username")
    Optional<UserEntity> findByUsernameWithUserInfo(@Param("username") String username);

    Optional<UserEntity> findById(Integer userId);

    // ===== Queries tối ưu cho RBAC với better separation =====
    
    @Query("SELECT DISTINCT u FROM UserEntity u " +
           "LEFT JOIN FETCH u.roles r " +
           "WHERE u.email = :email")
    Optional<UserEntity> findByEmailWithRoles(@Param("email") String email);

    @Query("SELECT DISTINCT u FROM UserEntity u " +
           "LEFT JOIN FETCH u.roles r " +
           "WHERE u.username = :username")
    Optional<UserEntity> findByUsernameWithRoles(@Param("username") String username);

    @Query("SELECT DISTINCT u FROM UserEntity u " +
           "LEFT JOIN FETCH u.userPermissions up " +
           "LEFT JOIN FETCH up.permission " +
           "WHERE u.email = :email")
    Optional<UserEntity> findByEmailWithDirectPermissions(@Param("email") String email);

    // Query riêng để load role permissions
    @Query("SELECT DISTINCT u FROM UserEntity u " +
           "JOIN FETCH u.roles r " +
           "JOIN FETCH r.permissions " +
           "WHERE u.email = :email")
    Optional<UserEntity> findByEmailWithRolePermissions(@Param("email") String email);

    // Query tổng hợp (có thể gây N+1 hoặc Cartesian product)
    @Query("SELECT DISTINCT u FROM UserEntity u " +
           "LEFT JOIN FETCH u.roles r " +
           "LEFT JOIN FETCH r.permissions " +
           "LEFT JOIN FETCH u.userPermissions up " +
           "LEFT JOIN FETCH up.permission " +
           "WHERE u.email = :email")
    Optional<UserEntity> findByEmailWithRolesAndPermissions(@Param("email") String email);

    @Query("SELECT DISTINCT u FROM UserEntity u " +
           "LEFT JOIN FETCH u.roles r " +
           "LEFT JOIN FETCH r.permissions " +
           "LEFT JOIN FETCH u.userPermissions up " +
           "LEFT JOIN FETCH up.permission " +
           "WHERE u.username = :username")
    Optional<UserEntity> findByUsernameWithRolesAndPermissions(@Param("username") String username);

    @Query("SELECT DISTINCT u FROM UserEntity u " +
           "LEFT JOIN FETCH u.roles r " +
           "LEFT JOIN FETCH r.permissions " +
           "LEFT JOIN FETCH u.userPermissions up " +
           "LEFT JOIN FETCH up.permission " +
           "WHERE u.id = :id")
    Optional<UserEntity> findByIdWithRolesAndPermissions(@Param("id") Integer id);

    boolean existsByUsername(String username);

    @Query("SELECT u FROM UserEntity u JOIN u.roles r WHERE r.name IN :roleNames AND u.isDeleted = false")
    Set<UserEntity> findByRoles_NameInAndIsDeletedFalse(@Param("roleNames") Set<String> roleNames);

    @Query("SELECT u FROM UserEntity u WHERE u.department.id IN :departmentIds AND u.isDeleted = false")
    Set<UserEntity> findAllByDepartment_IdInAndIsDeletedFalse(@Param("departmentIds") Set<Integer> departmentIds);

    /**
     * Tìm tất cả UserEntity (chưa bị xóa) thuộc về một hoặc nhiều vai trò, dựa trên danh sách Role ID.
     * @param roleIds Set các ID của vai trò.
     * @return Một Set các UserEntity duy nhất.
     */
    @Query("SELECT DISTINCT u FROM UserEntity u JOIN u.roles r WHERE r.id IN :roleIds AND u.isDeleted = false")
    Set<UserEntity> findByRoles_IdInAndIsDeletedFalse(@Param("roleIds") Set<Integer> roleIds);

    /**
     * Tìm tất cả UserEntity (chưa bị xóa) thuộc về một hoặc nhiều công ty, dựa trên danh sách Company ID.
     * @param companyIds Set các ID của công ty.
     * @return Một Set các UserEntity duy nhất.
     */
    @Query("SELECT DISTINCT u FROM UserEntity u JOIN u.employeeContracts ec WHERE ec.company.id IN :companyIds AND u.isDeleted = false AND ec.isDeleted = false")
    Set<UserEntity> findByCompanyIds(@Param("companyIds") Set<Integer> companyIds);

    /**
     * Tìm tất cả UserEntity (chưa bị xóa) là thành viên của một hoặc nhiều dự án, dựa trên danh sách Project ID.
     * @param projectIds Set các ID của dự án.
     * @return Một Set các UserEntity duy nhất.
     */
    @Query("SELECT DISTINCT pp.users FROM ProjectPermissionEntity pp WHERE pp.projects.id IN :projectIds AND pp.isDeleted = false")
    Set<UserEntity> findByProjectIds(@Param("projectIds") Set<Integer> projectIds);

    /**
     * Finds all non-deleted users belonging to a specific department.
     * @param departmentId The ID of the department.
     * @return A list of UserEntity.
     */
    List<UserEntity> findByDepartment_IdAndIsDeletedFalse(Integer departmentId);

    /*
     * [TỐI ƯU - Bước 1] Lấy thông tin User và các quyền gán trực tiếp.
     * Tải sẵn (fetch) các permission và resource liên quan đến quyền trực tiếp.
     */
    @Query("SELECT DISTINCT u FROM UserEntity u " +
            "LEFT JOIN FETCH u.userPermissions up " +
            "LEFT JOIN FETCH up.permission p " +
            "LEFT JOIN FETCH p.resource " +
            "WHERE u.id = :id")
    Optional<UserEntity> findByIdWithDirectPermissions(@Param("id") Integer id);

    /*
     * [TỐI ƯU - Bước 2] Lấy các vai trò (roles) của User và tải sẵn các quyền (permissions) của vai trò đó.
     * Điều này giúp tránh N+1 query khi duyệt qua từng vai trò để lấy quyền.
     */
    @Query("SELECT DISTINCT r FROM RoleEntity r " +
            "LEFT JOIN FETCH r.permissions p " +
            "LEFT JOIN FETCH p.resource " +
            "WHERE r IN :roles")
    Set<RoleEntity> findRolesWithPermissions(@Param("roles") Set<RoleEntity> roles);
}

