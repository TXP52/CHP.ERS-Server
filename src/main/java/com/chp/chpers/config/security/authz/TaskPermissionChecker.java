package com.chp.chpers.config.security.authz;

import com.chp.chpers.common.constant.ErrorEnum;
import com.chp.chpers.common.constant.OpEnum;
import com.chp.chpers.common.constant.ProjectRoleEnum;
import com.chp.chpers.common.constant.UserTaskEnum;
import com.chp.chpers.common.exception.APIException;
import com.chp.chpers.config.cache.PermissionCacheService;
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

import java.util.Objects;
import java.util.Optional;

@Component("permTask")
@RequiredArgsConstructor
@Slf4j
public class TaskPermissionChecker {
    private final PermissionCacheService cacheService;
    private final ProjectPermissionRepository projectPermissionRepo;
    private final TaskRepository taskRepo;
    private final UserTaskRepository userTaskRepo;

    /**
     * Kiểm tra quyền ĐỌC công việc.
     * Bất kỳ ai liên quan đến công việc (Assignee, Assigner, Approver, Observer)
     * hoặc là quản lý dự án (Giám đốc, Trưởng nhóm) đều có quyền đọc.
     */
    public boolean checkTaskDetailReadPermission(Integer taskId) {
        Integer currentUserId = getCurrentUserId();
        if (isUserRelatedToTask(taskId, currentUserId) || isProjectManagerOrLead(taskId, currentUserId)) {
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
        if (isAssigner(taskId, currentUserId) || isApprover(taskId, currentUserId) || isProjectManagerOrLead(taskId, currentUserId)) {
            return true;
        }
        throw new APIException(ErrorEnum.ACCESS_DENIED, "Bạn không có quyền cập nhật công việc này.");
    }

    /**
     * Kiểm tra quyền CẬP NHẬT TRẠNG THÁI công việc.
     * Cho phép các cấp quản lý dự án, người thực hiện (Assignee) và người duyệt (Approver).
     */
    public boolean checkTaskStatusUpdatePermission(Integer taskId) {
        Integer currentUserId = getCurrentUserId();
        if (isProjectManagerOrLead(taskId, currentUserId) || isAssignee(taskId, currentUserId) || isApprover(taskId, currentUserId)) {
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
        if (isApprover(taskId, currentUserId) || isProjectManagerOrLead(taskId, currentUserId)) {
            return true;
        }
        throw new APIException(ErrorEnum.ACCESS_DENIED, "Bạn không có quyền khôi phục trạng thái công việc này.");
    }

    /**
     * Kiểm tra xem người dùng có phải thành viên của dự án chứa công việc này không.
     */
    public boolean checkProjectMembershipByTaskId(Integer taskId) {
        if (taskId == null) {
            throw new APIException(ErrorEnum.INVALID_INPUT, "Cần có ID của công việc.");
        }
        TaskEntity task = taskRepo.findById(taskId)
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Không tìm thấy công việc với ID: " + taskId));

        if (task.getProjects() == null) {
            throw new APIException(ErrorEnum.INTERNAL_SERVER_ERROR, "Lỗi dữ liệu: Công việc không thuộc về dự án nào.");
        }

        return checkIsProjectMember(task.getProjects().getId());
    }

    // ============= CÁC HÀM HELPER (PRIVATE) =============

    private Integer getCurrentUserId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || !(auth.getPrincipal() instanceof UserDetailsImpl)) {
            throw new APIException(ErrorEnum.UNAUTHORIZED, "Không thể xác thực người dùng.");
        }
        return ((UserDetailsImpl) auth.getPrincipal()).getId();
    }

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

    /**
     * [HÀM MỚI] Kiểm tra xem người dùng có phải là Giám đốc dự án hoặc Trưởng nhóm của dự án chứa công việc này không.
     */
    private boolean isProjectManagerOrLead(Integer taskId, Integer userId) {
        TaskEntity task = taskRepo.findById(taskId).orElse(null);
        if (task == null || task.getProjects() == null) {
            return false;
        }

        return projectPermissionRepo.findByProjects_IdAndUsers_IdAndIsDeletedFalse(task.getProjects().getId(), userId)
                .map(permission -> {
                    try {
                        Integer roleCode = Integer.parseInt(permission.getRole());
                        return Objects.equals(roleCode, ProjectRoleEnum.PROJECT_DIRECTOR.getCode()) ||
                                Objects.equals(roleCode, ProjectRoleEnum.TEAM_LEAD.getCode());
                    } catch (NumberFormatException e) {
                        return false;
                    }
                })
                .orElse(false);
    }

    /**
     * Kiểm tra xem người dùng có phải thành viên của dự án không.
     */
    public boolean checkIsProjectMember(Integer projectId) {
        Integer currentUserId = getCurrentUserId();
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
}