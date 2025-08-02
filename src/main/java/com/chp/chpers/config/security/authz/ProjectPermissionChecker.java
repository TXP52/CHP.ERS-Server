package com.chp.chpers.config.security.authz;

import com.chp.chpers.common.constant.ErrorEnum;
import com.chp.chpers.common.constant.ProjectRoleEnum;
import com.chp.chpers.common.constant.UserTaskEnum;
import com.chp.chpers.common.exception.APIException;
import com.chp.chpers.config.cache.PermissionCacheService;
import com.chp.chpers.config.cache.UserContextCacheService;
import com.chp.chpers.config.security.user.UserDetailsImpl;
import com.chp.chpers.entity.ProjectPermissionEntity;
import com.chp.chpers.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.Objects;
import java.util.Optional;

@Component("permProject")
@RequiredArgsConstructor
@Slf4j

public class ProjectPermissionChecker {

    private final PermissionCacheService cacheService;
    private final ProjectPermissionRepository projectPermissionRepo;

    /**
     * HÀM CHECK MỚI: Kiểm tra quyền trong dự án.
     */
    public boolean checkProjectUpdatePermission(Integer projectId) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || !(auth.getPrincipal() instanceof UserDetailsImpl)) {
            throw new APIException(ErrorEnum.UNAUTHORIZED, "Không thể xác thực người dùng.");
        }
        Integer currentUserId = ((UserDetailsImpl) auth.getPrincipal()).getId();

        // Tầng 1: Kiểm tra quyền chung (RBAC)
        try {
            String generalPermission = "PROJECT:UPDATE";
            if (cacheService.loadPermissionsForUser(currentUserId).contains(generalPermission)) {
                log.info("User ID {} has general permission '{}' for project ID {}. Access granted.", currentUserId, generalPermission, projectId);
                return true;
            }
        } catch (Exception e) {
            log.warn("General permission check failed for user {}. Proceeding to contextual check for project ID {}.", currentUserId, projectId, e);
        }

        // Tầng 2: Kiểm tra quyền theo ngữ cảnh (vai trò trong dự án)
        // Nếu không có quyền chung, mới thực hiện các truy vấn DB để kiểm tra quyền riêng.
        log.info("User ID {} lacks general permission. Checking contextual role for project ID {}.", currentUserId, projectId);
        Optional<ProjectPermissionEntity> projectPermOpt = projectPermissionRepo
                .findByProjects_IdAndUsers_IdAndIsDeletedFalse(projectId, currentUserId);

        if (projectPermOpt.isPresent()) {
            try {
                String roleName = projectPermOpt.get().getRole();
                Integer userRoleCode = Integer.parseInt(roleName);

                if (Objects.equals(userRoleCode, ProjectRoleEnum.PROJECT_DIRECTOR.getCode()) ||
                        Objects.equals(userRoleCode, ProjectRoleEnum.DEPUTY_PROJECT_MANAGER.getCode())) {
                    log.info("User ID {} has role '{}' (code {}) in project ID {}. Access granted.", currentUserId, roleName, userRoleCode, projectId);
                    return true;
                }
            } catch (NumberFormatException e) {
                log.error("Could not parse role '{}' to an integer for user ID {} in project ID {}.",
                        projectPermOpt.get().getRole(), currentUserId, projectId, e);
            }
        }

        // Nếu không thỏa mãn điều kiện nào, từ chối truy cập
        log.warn("Access denied for user ID {} on project ID {}. No sufficient permissions found.", currentUserId, projectId);
        throw new APIException(ErrorEnum.ACCESS_DENIED, "Bạn không có quyền cập nhật dự án này.");
    }

    /**
     * HÀM CHECK MỚI: Kiểm tra quyền quản lý phân quyền trong dự án (gán, cập nhật, xoá nhân viên).
     * Cho phép nếu user có quyền chung PROJECT_PERMISSION:CREATE/UPDATE hoặc là Trưởng/Phó dự án.
     */
    public boolean checkProjectPermissionManagementPermission(Integer projectId) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || !(auth.getPrincipal() instanceof UserDetailsImpl)) {
            throw new APIException(ErrorEnum.UNAUTHORIZED, "Không thể xác thực người dùng.");
        }
        Integer currentUserId = ((UserDetailsImpl) auth.getPrincipal()).getId();

        // Tầng 1: Kiểm tra quyền chung (RBAC)
        try {
            String createPermission = "PROJECT_PERMISSION:CREATE";
            String updatePermission = "PROJECT_PERMISSION:UPDATE";
            var userPermissions = cacheService.loadPermissionsForUser(currentUserId);
            if (userPermissions.contains(createPermission) || userPermissions.contains(updatePermission)) {
                log.info("User ID {} has general permission for project permission management. Access granted.", currentUserId);
                return true;
            }
        } catch (Exception e) {
            log.warn("General permission check failed for user {}. Proceeding to contextual check for project ID {}.", currentUserId, projectId, e);
        }

        // Tầng 2: Kiểm tra quyền theo ngữ cảnh (vai trò trong dự án)
        log.info("User ID {} lacks general permission. Checking contextual role for project ID {}.", currentUserId, projectId);
        Optional<ProjectPermissionEntity> projectPermOpt = projectPermissionRepo
                .findByProjects_IdAndUsers_IdAndIsDeletedFalse(projectId, currentUserId);

        if (projectPermOpt.isPresent()) {
            try {
                String roleName = projectPermOpt.get().getRole();
                Integer userRoleCode = Integer.parseInt(roleName);

                if (Objects.equals(userRoleCode, ProjectRoleEnum.PROJECT_DIRECTOR.getCode()) ||
                        Objects.equals(userRoleCode, ProjectRoleEnum.DEPUTY_PROJECT_DIRECTOR.getCode()) ||
                        Objects.equals(userRoleCode, ProjectRoleEnum.PROJECT_MANAGER.getCode()) ||
                        Objects.equals(userRoleCode, ProjectRoleEnum.DEPUTY_PROJECT_MANAGER.getCode())) {
                    log.info("User ID {} has role '{}' (code {}) in project ID {}. Access granted.", currentUserId, roleName, userRoleCode, projectId);
                    return true;
                }
            } catch (NumberFormatException e) {
                log.error("Could not parse role '{}' to an integer for user ID {} in project ID {}.",
                        projectPermOpt.get().getRole(), currentUserId, projectId, e);
            }
        }

        // Nếu không thỏa mãn điều kiện nào, từ chối truy cập
        log.warn("Access denied for user ID {} on project ID {}. No sufficient permissions to manage project members.", currentUserId, projectId);
        throw new APIException(ErrorEnum.ACCESS_DENIED, "Bạn không có quyền quản lý phân quyền trong dự án này.");
    }
}
