package com.chp.chpers.repository;

import com.chp.chpers.entity.ProjectEntity;
import com.chp.chpers.entity.ProjectPermissionEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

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
}

