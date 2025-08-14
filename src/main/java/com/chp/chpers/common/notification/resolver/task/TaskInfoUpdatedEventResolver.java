package com.chp.chpers.common.notification.resolver.task;

import com.chp.chpers.common.event.task.TaskInfoUpdatedEvent;
import com.chp.chpers.common.notification.NotificationEventContextResolver;
import com.chp.chpers.entity.ProjectEntity;
import com.chp.chpers.entity.TaskEntity;
import com.chp.chpers.entity.UserEntity;
import com.chp.chpers.repository.TaskRepository;
import com.chp.chpers.repository.UserRepository;
import com.chp.chpers.util.NotificationContext;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEvent;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class TaskInfoUpdatedEventResolver implements NotificationEventContextResolver<TaskInfoUpdatedEvent> {

    private final UserRepository userRepo;
    private final TaskRepository taskRepo;
    private final ObjectMapper objectMapper;

    @Override
    public boolean supports(ApplicationEvent event) {
        return event instanceof TaskInfoUpdatedEvent;
    }

    @Override
    public Optional<NotificationContext> resolve(TaskInfoUpdatedEvent event) {
        Optional<UserEntity> actorOpt = userRepo.findOneByUsername(event.getActorUsername());
        Optional<TaskEntity> taskOpt = taskRepo.findById(event.getTaskId());

        TaskEntity task = taskOpt.get();
        ProjectEntity project = task.getProjects();

        if (actorOpt.isEmpty() || taskOpt.isEmpty()) {
            return Optional.empty();
        }

        // --- Tạo navigationPayload ---
        ObjectNode payload = objectMapper.createObjectNode();
        ObjectNode params = objectMapper.createObjectNode();
        payload.put("action", "VIEW_TASK_DETAIL");
        params.put("taskId", event.getTaskId());
        params.put("projectId", event.getProjectId());
        payload.set("params", params);
        // --- Kết thúc tạo navigationPayload ---

        return Optional.of(NotificationContext.builder()
                .actor(actorOpt.get())
                .targetUser(null)
                .additionalData(Map.of(
                        "task", task,
                        "project", project // Bổ sung thông tin dự án
                ))
                .navigationPayload(payload)
                .build());
    }
}