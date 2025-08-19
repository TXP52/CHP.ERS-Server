// chp-cdc/chp-ers.server/CHP-CDC-CHP-ERS.Server-4ce4e53b7652083ba142842c82dca9343c92b2c2/src/main/java/com/chp/chpers/repository/ProjectPermissionRepository.java

package com.chp.chpers.repository;

import com.chp.chpers.entity.ProjectPermissionEntity;
import com.chp.chpers.entity.UserEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

public interface ProjectPermissionRepository extends JpaRepository<ProjectPermissionEntity, Integer>, JpaSpecificationExecutor<ProjectPermissionEntity> {
    /**
     * Tìm tất cả các quyền dự án (chưa bị xóa) của một người dùng cụ thể.
     * Spring Data JPA sẽ tự động tạo query dựa trên tên phương thức.
     * @param userId ID của người dùng
     * @return Danh sách các ProjectPermissionEntity
     */
    List<ProjectPermissionEntity> findByUsers_IdAndIsDeletedFalse(Integer userId);

    /**
     * Tìm quyền của một user trong một project, chỉ trả về bản ghi chưa bị xóa.
     */
    Optional<ProjectPermissionEntity> findByProjects_IdAndUsers_IdAndIsDeletedFalse(Integer projectId, Integer userId);

    /**
     * Tìm tất cả các quyền (tương đương thành viên) trong một dự án.
     * Fetch user và userInfo để tránh N+1 query sau này.
     */
    @Query("""
        SELECT pp FROM ProjectPermissionEntity pp
        JOIN FETCH pp.users u
        LEFT JOIN FETCH u.userInfo
        WHERE pp.projects.id = :projectId AND pp.isDeleted = false
    """)
    List<ProjectPermissionEntity> findAllMembersByProjectId(@Param("projectId") Integer projectId);


    /**
     * [TỐI ƯU] Tìm và vô hiệu hóa tất cả các quyền của một dự án.
     * @param projectId ID của dự án.
     * @return Danh sách các ProjectPermissionEntity đã được cập nhật.
     */
    List<ProjectPermissionEntity> findByProjects_IdAndIsDeletedFalse(Integer projectId);


    /**
     * [TỐI ƯU] Lấy Project Manager của một danh sách dự án.
     * @param projectIds Danh sách ID của các dự án.
     * @return Map với key là Project ID và value là UserEntity của Project Manager.
     */
    @Query("""
        SELECT p FROM ProjectPermissionEntity p
        JOIN FETCH p.users u
        LEFT JOIN FETCH u.userInfo
        WHERE p.projects.id IN :projectIds
        AND p.role = '0'
        AND p.isDeleted = false
    """)
    List<ProjectPermissionEntity> findProjectManagersForProjects(@Param("projectIds") List<Integer> projectIds);

    default Map<Integer, UserEntity> findProjectManagersMapForProjects(List<Integer> projectIds) {
        if (projectIds == null || projectIds.isEmpty()) {
            return Collections.emptyMap();
        }
        return findProjectManagersForProjects(projectIds).stream()
                .collect(Collectors.toMap(p -> p.getProjects().getId(), ProjectPermissionEntity::getUsers, (u1, u2) -> u1));
    }

    /**
     * [THÊM MỚI] Tìm tất cả các quyền quản lý dự án (vai trò 0, 1, 2, 3) của một người dùng.
     * @param userId ID của người dùng.
     * @param managerRoleCodes Danh sách các mã vai trò quản lý.
     * @return Danh sách các ProjectPermissionEntity.
     */
    @Query("""
        SELECT pp FROM ProjectPermissionEntity pp
        JOIN FETCH pp.projects p
        WHERE pp.users.id = :userId
        AND pp.isDeleted = false
        AND p.isDeleted = false
        AND pp.role IN :managerRoleCodes
    """)
    List<ProjectPermissionEntity> findManagementRolesForUser(@Param("userId") Integer userId, @Param("managerRoleCodes") List<String> managerRoleCodes);
}