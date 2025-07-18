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
            throw new APIException(ErrorEnum.ACCESS_DENIED, "Chỉ người được giao (Assignee) mới có quyền cập nhật công việc này.");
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
}
