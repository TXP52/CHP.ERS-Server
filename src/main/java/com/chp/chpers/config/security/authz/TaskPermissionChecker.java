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


    /**
     * Kiểm tra xem người dùng hiện tại có phải là Assignee của một công việc cụ thể không.
     * @param taskId ID của công việc cần kiểm tra.
     * @return true nếu là Assignee.
     * @throws APIException nếu không phải.
     */
    public boolean checkIsTaskAssignee(Integer taskId) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || !(auth.getPrincipal() instanceof UserDetailsImpl)) {
            throw new APIException(ErrorEnum.UNAUTHORIZED, "Không thể xác thực người dùng.");
        }
        Integer currentUserId = ((UserDetailsImpl) auth.getPrincipal()).getId();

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
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || !(auth.getPrincipal() instanceof UserDetailsImpl)) {
            throw new APIException(ErrorEnum.UNAUTHORIZED, "Không thể xác thực người dùng.");
        }
        Integer currentUserId = ((UserDetailsImpl) auth.getPrincipal()).getId();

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
                        (ut.getRole().equals(UserTaskEnum.ASSIGNER.getCode()) ||
                                ut.getRole().equals(UserTaskEnum.APPROVER.getCode())));

        if (hasTaskSpecificRole) {
            log.info("User ID {} has a specific role (Assignee/Assigner/Approver) for task ID {}. Access granted.", currentUserId, taskId);
            return true;
        }

        // Nếu không thỏa mãn bất kỳ điều kiện nào, từ chối truy cập
        log.warn("Access denied for user ID {} on task ID {}. No general or contextual permission found.", currentUserId, taskId);
        throw new APIException(ErrorEnum.ACCESS_DENIED, "Bạn không có quyền thực hiện hành động này trên công việc.");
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
     * @param taskId ID của công việc cần kiểm tra.
     * @return true nếu là Assignee hoặc Approver.
     * @throws APIException nếu không phải.
     */
    public boolean checkTaskStatusUpdatePermission(Integer taskId) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || !(auth.getPrincipal() instanceof UserDetailsImpl)) {
            throw new APIException(ErrorEnum.UNAUTHORIZED, "Không thể xác thực người dùng.");
        }
        Integer currentUserId = ((UserDetailsImpl) auth.getPrincipal()).getId();

        boolean canUpdate = userTaskRepo.existsByTasks_IdAndUsers_IdAndRole(
                taskId,
                currentUserId,
                UserTaskEnum.ASSIGNEE.getCode()
        ) || userTaskRepo.existsByTasks_IdAndUsers_IdAndRole(
                taskId,
                currentUserId,
                UserTaskEnum.APPROVER.getCode()
        );

        if (canUpdate) {
            return true;
        } else {
            throw new APIException(ErrorEnum.ACCESS_DENIED, "Bạn không phải là người được chỉ định hoặc người duyệt cho công việc này.");
        }
    }

}
