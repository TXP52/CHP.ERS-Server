
package com.chp.chpers.common.notification.resolver.task;

import com.chp.chpers.common.event.task.TaskDeletedEvent;
import com.chp.chpers.common.notification.NotificationEventContextResolver;
import com.chp.chpers.entity.ProjectEntity;
import com.chp.chpers.entity.TaskEntity;
import com.chp.chpers.entity.UserEntity;
import com.chp.chpers.repository.ProjectRepository;
import com.chp.chpers.repository.TaskRepository;
import com.chp.chpers.repository.UserRepository;
import com.chp.chpers.util.NotificationContext;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEvent;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class TaskDeletedEventResolver implements NotificationEventContextResolver<TaskDeletedEvent> {

    private final UserRepository userRepo;
    private final TaskRepository taskRepo;
    private final ProjectRepository projectRepo;
    private final ObjectMapper objectMapper;

    @Override
    public boolean supports(ApplicationEvent event) {
        return event instanceof TaskDeletedEvent;
    }

    @Override
    public Optional<NotificationContext> resolve(TaskDeletedEvent event) {
        Optional<UserEntity> actorOpt = userRepo.findOneByUsername(event.getActorUsername());
        Optional<ProjectEntity> projectOpt = projectRepo.findById(event.getProjectId());

        if (actorOpt.isEmpty() || projectOpt.isEmpty()) {
            return Optional.empty();
        }

        // --- Tạo navigationPayload ---
        ObjectNode payload = objectMapper.createObjectNode();
        ObjectNode params = objectMapper.createObjectNode();
        payload.put("action", "VIEW_PROJECT_DETAIL");
        params.put("projectId", event.getProjectId());
        payload.set("params", params);
        // --- Kết thúc tạo navigationPayload ---

        // Tạo additionalData với thông tin task đã bị xóa
        Map<String, Object> additionalData = new HashMap<>();
        additionalData.put("project", projectOpt.get());
        additionalData.put("deletedTaskTitle", event.getTaskTitle());
        additionalData.put("deletedTaskId", event.getTaskId());

        // Thử lấy task entity nếu còn tồn tại (trong trường hợp soft delete)
        Optional<TaskEntity> taskOpt = taskRepo.findById(event.getTaskId());
        if (taskOpt.isPresent()) {
            additionalData.put("task", taskOpt.get());
        }

        return Optional.of(NotificationContext.builder()
                .actor(actorOpt.get())
                // TargetUser sẽ được xác định bởi recipientType trong template
                .targetUser(null)
                .additionalData(additionalData)
                .navigationPayload(payload)
                .build());
    }
}