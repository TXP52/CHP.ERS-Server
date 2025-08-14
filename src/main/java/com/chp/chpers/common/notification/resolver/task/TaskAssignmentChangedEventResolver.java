package com.chp.chpers.common.notification.resolver.task;

import com.chp.chpers.common.event.task.TaskAssignmentChangedEvent;
import com.chp.chpers.common.notification.NotificationEventContextResolver;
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
public class TaskAssignmentChangedEventResolver implements NotificationEventContextResolver<TaskAssignmentChangedEvent> {

    private final UserRepository userRepo;
    private final TaskRepository taskRepo;
    private final ObjectMapper objectMapper;

    @Override
    public boolean supports(ApplicationEvent event) {
        return event instanceof TaskAssignmentChangedEvent;
    }

    @Override
    public Optional<NotificationContext> resolve(TaskAssignmentChangedEvent event) {
        Optional<UserEntity> actorOpt = userRepo.findOneByUsername(event.getActorUsername());
        Optional<TaskEntity> taskOpt = taskRepo.findById(event.getTaskId());
        Optional<UserEntity> targetUserOpt = userRepo.findById(event.getTargetUserId());

        if (actorOpt.isEmpty() || taskOpt.isEmpty() || targetUserOpt.isEmpty()) {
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
                .targetUser(targetUserOpt.get()) // Target user rõ ràng cho assignment
                .additionalData(Map.of(
                        "task", taskOpt.get(),
                        "project", taskOpt.get().getProjects(),
                        "changeType", event.getChangeType(),
                        "role", event.getRole()
                ))
                .navigationPayload(payload)
                .build());
    }
}