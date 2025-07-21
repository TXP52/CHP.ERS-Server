package com.chp.chpers.config.security.authz;

import com.chp.chpers.common.constant.ErrorEnum;
import com.chp.chpers.common.constant.OpEnum;
import com.chp.chpers.common.constant.UserTaskEnum;
import com.chp.chpers.common.exception.APIException;
import com.chp.chpers.config.cache.PermissionCacheService;
import com.chp.chpers.config.cache.UserContextCacheService;
import com.chp.chpers.config.security.user.UserDetailsImpl;
import com.chp.chpers.dto.UserContextDTO;
import com.chp.chpers.entity.ProjectEntity;
import com.chp.chpers.entity.ProjectPermissionEntity;
import com.chp.chpers.entity.TaskEntity;
import com.chp.chpers.repository.ProjectPermissionRepository;
import com.chp.chpers.repository.ProjectRepository;
import com.chp.chpers.repository.TaskRepository;
import com.chp.chpers.repository.UserTaskRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component("perm")
@RequiredArgsConstructor
@Slf4j
public class PermissionChecker {

    private final PermissionCacheService cacheService;
    private final UserContextCacheService userContextCache;
    private final ProjectPermissionRepository projectPermissionRepo;
    private final TaskRepository taskRepo;
    private final UserTaskRepository userTaskRepo;
    private final ProjectRepository projectRepo;


    public boolean check(String resource, OpEnum op) {

        if (resource == null || op == null) {
            throw new  APIException(ErrorEnum.ACCESS_DENIED);
        }

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) {
            throw new APIException(ErrorEnum.ACCESS_DENIED);
        }

        try {
            Integer userId = ((UserDetailsImpl) auth.getPrincipal()).getId();
            String want = resource + ":" + op.name();
            boolean hasPermission = cacheService.loadPermissionsForUser(userId).contains(want);
            if (!hasPermission) {
                throw new  APIException(ErrorEnum.ACCESS_DENIED);
            }
            
            return true;
        } catch (ClassCastException e) {
            log.error("Failed to get user details from authentication principal", e);
            return false;
        }
    }

    /**
     * Method để check permission từ annotation hiện tại trong call stack
     */
    public boolean checkWithAnnotation() {
        // Lấy method hiện tại từ call stack
        StackTraceElement[] stackTrace = Thread.currentThread().getStackTrace();
        
        for (StackTraceElement element : stackTrace) {
            try {
                Class<?> clazz = Class.forName(element.getClassName());
                java.lang.reflect.Method[] methods = clazz.getDeclaredMethods();
                
                for (java.lang.reflect.Method method : methods) {
                    if (method.getName().equals(element.getMethodName())) {
                        CheckPermission annotation = method.getAnnotation(CheckPermission.class);
                        if (annotation != null) {
                            return check(annotation.resource(), annotation.op());
                        }
                    }
                }
            } catch (ClassNotFoundException e) {
                log.debug("Could not load class: {}", element.getClassName());
            }
        }
        
        log.warn("No @CheckPermission annotation found in call stack");
        return false;
    }

    /**
     * HÀM CHECK MỚI: Kiểm tra quyền trong một phòng ban cụ thể.
     */
    public boolean checkPermissionForDepartment(Integer departmentId, String resource, OpEnum op) {
        UserContextDTO context = getAuthenticatedUserContext();

        // 1. Kiểm tra thuộc tính phòng ban
        if (context.departmentId() == null || !context.departmentId().equals(departmentId)) {
            throw new APIException(ErrorEnum.ACCESS_DENIED, "Bạn không có quyền trên phòng ban này.");
        }

        // 2. Nếu thuộc tính khớp, kiểm tra quyền RBAC như bình thường
        return check(resource, op);
    }

    /**
     * HÀM CHECK MỚI: Kiểm tra quyền trong một công ty cụ thể.
     */
    public boolean checkPermissionForCompany(Integer companyId, String resource, OpEnum op) {
        UserContextDTO context = getAuthenticatedUserContext();

        // 1. Kiểm tra thuộc tính công ty
        if (!context.companyIds().contains(companyId)) {
            throw new APIException(ErrorEnum.ACCESS_DENIED, "Bạn không có quyền trên công ty này.");
        }

        // 2. Nếu thuộc tính khớp, kiểm tra quyền RBAC
        return check(resource, op);
    }

    // Hàm tiện ích để lấy context của user đang đăng nhập
    private UserContextDTO getAuthenticatedUserContext() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof UserDetailsImpl userDetails)) {
            throw new APIException(ErrorEnum.ACCESS_DENIED, "Xác thực không hợp lệ.");
        }
        return userContextCache.getUserContext(userDetails.getId());
    }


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
            String role = projectPermOpt.get().getRole();
            if ("Project Manager".equalsIgnoreCase(role) || "Phó dự án".equalsIgnoreCase(role)) {
                log.info("User ID {} is a '{}' for project ID {}. Access granted.", currentUserId, role, projectId);
                return true;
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
            String role = projectPermOpt.get().getRole();
            if ("Project Manager".equalsIgnoreCase(role) || "Phó dự án".equalsIgnoreCase(role)) {
                log.info("User ID {} is a '{}' for project ID {}. Access granted for permission management.", currentUserId, role, projectId);
                return true;
            }
        }

        // Nếu không thỏa mãn điều kiện nào, từ chối truy cập
        log.warn("Access denied for user ID {} on project ID {}. No sufficient permissions to manage project members.", currentUserId, projectId);
        throw new APIException(ErrorEnum.ACCESS_DENIED, "Bạn không có quyền quản lý phân quyền trong dự án này.");
    }

}