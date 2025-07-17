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
     * HÀM CHECK MỚI: Kiểm tra quyền trong đầu mục công việc.
     */
    public boolean checkTaskUpdatePermission(Integer taskId) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || !(auth.getPrincipal() instanceof UserDetailsImpl)) {
            throw new APIException(ErrorEnum.UNAUTHORIZED, "Không thể xác thực người dùng.");
        }
        Integer currentUserId = ((UserDetailsImpl) auth.getPrincipal()).getId();

        // =========== TẦNG 1: KIỂM TRA QUYỀN CHUNG (RBAC) ===========
        try {
            // Lấy bộ quyền chung của user từ cache
            String generalPermission = "TASK:UPDATE";
            if (cacheService.loadPermissionsForUser(currentUserId).contains(generalPermission)) {
                log.info("User ID {} has general permission '{}'. Access granted.", currentUserId, generalPermission);
                return true; // Có quyền chung -> cho phép ngay, không cần kiểm tra thêm.
            }
        } catch (Exception e) {
            // Bỏ qua nếu có lỗi khi check quyền chung, để tiếp tục check quyền riêng
            log.warn("General permission check failed or permission not found. Proceeding to contextual check.", e.getMessage());
        }

        // =========== TẦNG 2: KIỂM TRA QUYỀN RIÊNG (THEO NGỮ CẢNH) ===========
        // Nếu không có quyền chung, mới thực hiện các truy vấn DB để kiểm tra quyền riêng.
        log.info("User ID {} does not have general permission. Checking contextual permissions for task ID {}.", currentUserId, taskId);
        TaskEntity task = taskRepo.findById(taskId)
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Không tìm thấy công việc với ID: " + taskId));

        // 2a. Kiểm tra vai trò trong dự án (Trưởng/Phó dự án)
        if (task.getProjects() != null) {
            Optional<ProjectPermissionEntity> projectPerm = projectPermissionRepo
                    .findByProjects_IdAndUsers_IdAndIsDeletedFalse(task.getProjects().getId(), currentUserId);
            if (projectPerm.isPresent()) {
                String role = projectPerm.get().getRole();
                if ("Project Manager".equalsIgnoreCase(role) || "Phó dự án".equalsIgnoreCase(role)) {
                    log.info("User ID {} is a '{}' for the project. Access granted.", currentUserId, role);
                    return true;
                }
            }
        }

        // 2b. Kiểm tra vai trò trong công việc (Assigner, Assignee, Approver)
        boolean hasTaskSpecificRole = userTaskRepo.findByTasks_Id(taskId).stream()
                .anyMatch(ut -> ut.getUsers().getId().equals(currentUserId) &&
                        (ut.getRole().equals(UserTaskEnum.ASSIGNEE.getCode()) ||
                                ut.getRole().equals(UserTaskEnum.ASSIGNER.getCode()) ||
                                ut.getRole().equals(UserTaskEnum.APPROVER.getCode())));

        if (hasTaskSpecificRole) {
            log.info("User ID {} has a specific role (Assignee/Assigner/Approver) for task ID {}. Access granted.", currentUserId, taskId);
            return true;
        }

        // Nếu không thỏa mãn bất kỳ điều kiện nào, từ chối truy cập
        log.warn("Access denied for user ID {} on task ID {}. No general or contextual permission found.", currentUserId, taskId);
        throw new APIException(ErrorEnum.ACCESS_DENIED, "Bạn không có quyền thực hiện hành động này trên công việc.");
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