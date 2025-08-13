package com.chp.chpers.config.security.authz;

import com.chp.chpers.common.constant.ErrorEnum;
import com.chp.chpers.common.constant.OpEnum;
import com.chp.chpers.common.constant.ProjectRoleEnum;
import com.chp.chpers.common.constant.UserTaskEnum;
import com.chp.chpers.common.exception.APIException;
import com.chp.chpers.config.cache.PermissionCacheService;
import com.chp.chpers.config.cache.UserContextCacheService;
import com.chp.chpers.config.security.user.UserDetailsImpl;
import com.chp.chpers.entity.ProjectPermissionEntity;
import com.chp.chpers.entity.TaskEntity;
import com.chp.chpers.repository.*;
import com.chp.chpers.util.CommonUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component("permTask")
@RequiredArgsConstructor
@Slf4j

public class TaskPermissionChecker {
    private final PermissionCacheService cacheService;
    private final UserContextCacheService userContextCache;
    private final ProjectPermissionRepository projectPermissionRepo;
    private final TaskRepository taskRepo;
    private final UserTaskRepository userTaskRepo;
    private final ProjectRepository projectRepo;
    private final UserRepository userRepo;


    /**
     * Kiểm tra xem người dùng hiện tại có phải là Assignee của một công việc cụ thể không.
     * @param taskId ID của công việc cần kiểm tra.
     * @return true nếu là Assignee.
     * @throws APIException nếu không phải.
     */
    public boolean checkIsTaskAssignee(Integer taskId) {
        Integer currentUserId = getCurrentUserId();

        boolean isAssignee = userTaskRepo.existsByTasks_IdAndUsers_IdAndRole(
                taskId,
                currentUserId,
                UserTaskEnum.ASSIGNEE.getCode()
        );

        if (isAssignee) {
            return true;
        } else {
            throw new APIException(ErrorEnum.ACCESS_DENIED, "Bạn không phải là người được chỉ định cho công việc này.");
        }
    }

    /**
     * Kiểm tra xem người dùng hiện tại có phải là người liên quan đến công việc không.
     * @param taskId ID của công việc cần kiểm tra.
     * @return true nếu là người liên quan.
     * @throws APIException nếu không phải.
     */
    public boolean checkIsUserRelatedToTask(Integer taskId) {
        Integer currentUserId = getCurrentUserId();

        boolean isRelated = userTaskRepo.existsByTasks_IdAndUsers_Id(taskId, currentUserId);

        if (isRelated) {
            return true;
        } else {
            throw new APIException(ErrorEnum.ACCESS_DENIED, "Bạn không phải là người liên quan đến công việc này.");
        }
    }

    /**
     * Kiểm tra xem người dùng có phải thành viên của dự án.
     */
    public boolean checkIsProjectMember(Integer projectId) {
        Integer currentUserId = CommonUtils.getCurrentUserId();
        if (currentUserId == null) {
            throw new APIException(ErrorEnum.UNAUTHORIZED, "Không thể xác thực người dùng.");
        }

        if (projectId == null) {
            throw new APIException(ErrorEnum.INVALID_INPUT, "Cần có ID của dự án.");
        }

        boolean isMember = projectPermissionRepo.findByProjects_IdAndUsers_IdAndIsDeletedFalse(projectId, currentUserId).isPresent();

        if (isMember) {
            return true;
        } else {
            throw new APIException(ErrorEnum.ACCESS_DENIED, "Bạn không phải là thành viên của dự án này.");
        }
    }

    /**
     * Kiểm tra quyền ĐỌC công việc.
     * Bất kỳ ai liên quan đến công việc hoặc là quản lý cấp cao của dự án đều có quyền đọc.
     */
    public boolean checkTaskDetailReadPermission(Integer taskId) {
        Integer currentUserId = getCurrentUserId();
        if (isUserRelatedToTask(taskId, currentUserId) ||
                isProjectDirector(taskId, currentUserId) ||
                isDeputyProjectDirector(taskId, currentUserId) ||
                isProjectManager(taskId, currentUserId) ||
                isDeputyProjectManager(taskId, currentUserId)) {
            return true;
        }
        throw new APIException(ErrorEnum.ACCESS_DENIED, "Bạn không có quyền xem công việc này.");
    }

    /**
     * Kiểm tra quyền CẬP NHẬT thông tin công việc.
     * Chỉ người giao việc (Assigner), người duyệt (Approver), hoặc các cấp quản lý dự án mới có quyền.
     */
    public boolean checkTaskUpdatePermission(Integer taskId) {
        Integer currentUserId = getCurrentUserId();
        if (isAssigner(taskId, currentUserId) ||
                isApprover(taskId, currentUserId) ||
                isProjectDirector(taskId, currentUserId) ||
                isDeputyProjectDirector(taskId, currentUserId) ||
                isProjectManager(taskId, currentUserId) ||
                isDeputyProjectManager(taskId, currentUserId)) {
            return true;
        }
        throw new APIException(ErrorEnum.ACCESS_DENIED, "Bạn không có quyền cập nhật công việc này.");
    }

    /** Kiểm tra xem người dùng có phải là thành viên của dự án chứa công việc này không.
     * @param taskId ID của công việc (trong trường hợp này là parentId) để tìm ra dự án.
     * @return true nếu là thành viên dự án.
     * @throws APIException nếu không phải.
     */
    public boolean checkProjectMembershipByTaskId(Integer taskId) {
        if (taskId == null) {
            throw new APIException(ErrorEnum.INVALID_INPUT, "Cần có ID của công việc.");
        }
        // Tìm công việc để lấy thông tin dự án
        TaskEntity task = taskRepo.findById(taskId)
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Không tìm thấy công việc với ID: " + taskId));

        if (task.getProjects() == null) {
            throw new APIException(ErrorEnum.INTERNAL_SERVER_ERROR, "Lỗi dữ liệu: Công việc không thuộc về dự án nào.");
        }

        // Tái sử dụng logic kiểm tra thành viên dự án đã có
        return checkIsProjectMember(task.getProjects().getId());
    }

    /**
     * Kiểm tra quyền CẬP NHẬT TRẠNG THÁI công việc.
     * Cho phép các cấp quản lý dự án, người thực hiện (Assignee) và người duyệt (Approver).
     */
    public boolean checkTaskStatusUpdatePermission(Integer taskId) {
        Integer currentUserId = getCurrentUserId();
        if (isProjectDirector(taskId, currentUserId) ||
                isDeputyProjectDirector(taskId, currentUserId) ||
                isProjectManager(taskId, currentUserId) ||
                isDeputyProjectManager(taskId, currentUserId) ||
                isAssignee(taskId, currentUserId) ||
                isApprover(taskId, currentUserId)) {
            return true;
        }
        throw new APIException(ErrorEnum.ACCESS_DENIED, "Bạn không có quyền cập nhật trạng thái cho công việc này.");
    }

    /**
     * Kiểm tra quyền HOÀN TÁC trạng thái công việc.
     * Chỉ cho phép người phê duyệt (Approver) hoặc các cấp quản lý dự án.
     */
    public boolean checkTaskRevertPermission(Integer taskId) {
        Integer currentUserId = getCurrentUserId();
        if (isApprover(taskId, currentUserId) ||
                isProjectDirector(taskId, currentUserId) ||
                isDeputyProjectDirector(taskId, currentUserId) ||
                isProjectManager(taskId, currentUserId) ||
                isDeputyProjectManager(taskId, currentUserId)) {
            return true;
        }
        throw new APIException(ErrorEnum.ACCESS_DENIED, "Bạn không có quyền khôi phục trạng thái công việc này.");
    }


    // ========== Private : KIỂM TRA QUYỀN TRUY CẬP CÔNG VIỆC ===========
    private boolean checkTaskPermission(Integer taskId, OpEnum operation) {
        Integer currentUserId = getCurrentUserId();

        // Tầng 1: Kiểm tra quyền chung (RBAC)
        try {
            String generalPermission = "TASK:" + operation.name();
            if (cacheService.loadPermissionsForUser(currentUserId).contains(generalPermission)) {
                log.info("User ID {} has general permission '{}'. Access granted.", currentUserId, generalPermission);
                return true;
            }
        } catch (Exception e) {
            log.warn("General permission check failed or permission not found. Proceeding to contextual check.", e.getMessage());
        }

        // Tầng 2: Kiểm tra quyền riêng (theo ngữ cảnh)
        log.info("User ID {} does not have general permission. Checking contextual permissions for task ID {}.", currentUserId, taskId);
        TaskEntity task = taskRepo.findById(taskId)
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Không tìm thấy công việc với ID: " + taskId));

        // 2a. Kiểm tra vai trò trong dự án (Trưởng/Phó dự án có toàn quyền)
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

        // 2b. Kiểm tra vai trò cụ thể trong công việc
        boolean hasTaskSpecificRole = userTaskRepo.findByTasks_Id(taskId).stream()
                .anyMatch(ut -> ut.getUsers().getId().equals(currentUserId) &&
                        (
                                // Assigner và Approver có quyền update (và cả read)
                                ut.getRole().equals(UserTaskEnum.ASSIGNER.getCode()) ||
                                ut.getRole().equals(UserTaskEnum.APPROVER.getCode()) ||
                                // Assignee và Observer chỉ có quyền read
                                (operation == OpEnum.READ && (ut.getRole().equals(UserTaskEnum.ASSIGNEE.getCode()) || ut.getRole().equals(UserTaskEnum.OBSERVER.getCode())))
                        )
                );

        if (hasTaskSpecificRole) {
            log.info("User ID {} has a specific role for task ID {}. Access granted for {} operation.", currentUserId, taskId, operation);
            return true;
        }
        log.warn("Access denied for user ID {} on task ID {}. No general or contextual permission found.", currentUserId, taskId);
        throw new APIException(ErrorEnum.ACCESS_DENIED, "Bạn không có quyền thực hiện hành động này trên công việc.");
    }

    /**
     * Phương thức private để lấy ID người dùng hiện tại từ SecurityContext.
     * @return ID của người dùng hiện tại.
     * @throws APIException nếu không thể xác thực người dùng.
     */
    private Integer getCurrentUserId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || !(auth.getPrincipal() instanceof UserDetailsImpl)) {
            throw new APIException(ErrorEnum.UNAUTHORIZED, "Không thể xác thực người dùng.");
        }
        return ((UserDetailsImpl) auth.getPrincipal()).getId();
    }

    // Các hàm check vai trò trong công việc
    private boolean isUserRelatedToTask(Integer taskId, Integer userId) {
        return userTaskRepo.existsByTasks_IdAndUsers_Id(taskId, userId);
    }

    private boolean isAssigner(Integer taskId, Integer userId) {
        return userTaskRepo.existsByTasks_IdAndUsers_IdAndRole(taskId, userId, UserTaskEnum.ASSIGNER.getCode());
    }

    private boolean isApprover(Integer taskId, Integer userId) {
        return userTaskRepo.existsByTasks_IdAndUsers_IdAndRole(taskId, userId, UserTaskEnum.APPROVER.getCode());
    }

    private boolean isAssignee(Integer taskId, Integer userId) {
        return userTaskRepo.existsByTasks_IdAndUsers_IdAndRole(taskId, userId, UserTaskEnum.ASSIGNEE.getCode());
    }

    private boolean isObserver(Integer taskId, Integer userId) {
        return userTaskRepo.existsByTasks_IdAndUsers_IdAndRole(taskId, userId, UserTaskEnum.OBSERVER.getCode());
    }

    // Các hàm check vai trò trong dự án
    private boolean hasProjectRole(Integer projectId, Integer userId, ProjectRoleEnum role) {
        return projectPermissionRepo.findByProjects_IdAndUsers_IdAndIsDeletedFalse(projectId, userId)
                .map(permission -> String.valueOf(role.getCode()).equals(permission.getRole()))
                .orElse(false);
    }

    private boolean isProjectDirector(Integer projectId, Integer userId) {
        return hasProjectRole(projectId, userId, ProjectRoleEnum.PROJECT_DIRECTOR);
    }

    private boolean isDeputyProjectDirector(Integer projectId, Integer userId) {
        return hasProjectRole(projectId, userId, ProjectRoleEnum.DEPUTY_PROJECT_DIRECTOR);
    }

    private boolean isProjectManager(Integer projectId, Integer userId) {
        return hasProjectRole(projectId, userId, ProjectRoleEnum.PROJECT_MANAGER);
    }

    private boolean isDeputyProjectManager(Integer projectId, Integer userId) {
        return hasProjectRole(projectId, userId, ProjectRoleEnum.DEPUTY_PROJECT_MANAGER);
    }

    private boolean isEmployee(Integer projectId, Integer userId) {
        return hasProjectRole(projectId, userId, ProjectRoleEnum.EMPLOYEE);
    }


}
