package com.chp.chpers.config.security.authz;

import com.chp.chpers.common.constant.ErrorEnum;
import com.chp.chpers.common.constant.ProjectRoleEnum;
import com.chp.chpers.common.exception.APIException;
import com.chp.chpers.config.cache.PermissionCacheService;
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
     * Kiểm tra quyền cập nhật thông tin dự án.
     * CHỈ CÓ Giám đốc dự án có quyền.
     */
    public boolean checkProjectUpdatePermission(Integer projectId) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || !(auth.getPrincipal() instanceof UserDetailsImpl)) {
            throw new APIException(ErrorEnum.UNAUTHORIZED, "Không thể xác thực người dùng.");
        }
        Integer currentUserId = ((UserDetailsImpl) auth.getPrincipal()).getId();

        log.info("Checking project update permission for user ID {} on project ID {}.", currentUserId, projectId);
        Optional<ProjectPermissionEntity> projectPermOpt = projectPermissionRepo
                .findByProjects_IdAndUsers_IdAndIsDeletedFalse(projectId, currentUserId);

        if (projectPermOpt.isPresent()) {
            try {
                String roleValue = projectPermOpt.get().getRole();
                Integer userRoleCode = Integer.parseInt(roleValue);

                if (Objects.equals(userRoleCode, ProjectRoleEnum.PROJECT_DIRECTOR.getCode())) {
                    log.info("User ID {} has PROJECT_DIRECTOR role in project ID {}. Access granted.", currentUserId, projectId);
                    return true;
                }
            } catch (NumberFormatException e) {
                log.error("Could not parse role '{}' to an integer for user ID {} in project ID {}.",
                        projectPermOpt.get().getRole(), currentUserId, projectId, e);
            }
        }

        log.warn("Access denied for user ID {} on project ID {}. No sufficient permissions found.", currentUserId, projectId);
        throw new APIException(ErrorEnum.ACCESS_DENIED, "Bạn không có quyền cập nhật dự án này.");
    }

    /**
     * Kiểm tra quyền quản lý thành viên trong dự án (gán/xóa/sửa vai trò).
     * Chỉ Giám đốc dự án có quyền này.
     */
    public boolean checkProjectPermissionManagementPermission(Integer projectId) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || !(auth.getPrincipal() instanceof UserDetailsImpl)) {
            throw new APIException(ErrorEnum.UNAUTHORIZED, "Không thể xác thực người dùng.");
        }
        Integer currentUserId = ((UserDetailsImpl) auth.getPrincipal()).getId();

        log.info("Checking project member management permission for user ID {} on project ID {}.", currentUserId, projectId);
        Optional<ProjectPermissionEntity> projectPermOpt = projectPermissionRepo
                .findByProjects_IdAndUsers_IdAndIsDeletedFalse(projectId, currentUserId);

        if (projectPermOpt.isPresent()) {
            try {
                String roleValue = projectPermOpt.get().getRole();
                Integer userRoleCode = Integer.parseInt(roleValue);

                if (Objects.equals(userRoleCode, ProjectRoleEnum.PROJECT_DIRECTOR.getCode())) {
                    log.info("User ID {} has PROJECT_DIRECTOR role in project ID {}. Access granted.", currentUserId, projectId);
                    return true;
                }
            } catch (NumberFormatException e) {
                log.error("Could not parse role '{}' to an integer for user ID {} in project ID {}.",
                        projectPermOpt.get().getRole(), currentUserId, projectId, e);
            }
        }

        log.warn("Access denied for user ID {} on project ID {}. No sufficient permissions to manage project members.", currentUserId, projectId);
        throw new APIException(ErrorEnum.ACCESS_DENIED, "Bạn không có quyền quản lý phân quyền trong dự án này.");
    }
}