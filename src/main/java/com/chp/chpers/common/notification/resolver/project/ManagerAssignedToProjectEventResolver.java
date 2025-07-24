package com.chp.chpers.common.notification.resolver.project;

import com.chp.chpers.common.event.project.ManagerAssignedToProjectEvent;
import com.chp.chpers.common.notification.NotificationEventContextResolver;
import com.chp.chpers.entity.ProjectEntity;
import com.chp.chpers.entity.UserEntity;
import com.chp.chpers.repository.ProjectRepository;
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
public class ManagerAssignedToProjectEventResolver implements NotificationEventContextResolver<ManagerAssignedToProjectEvent> {

    private final UserRepository userRepo;
    private final ProjectRepository projectRepo;
    private final ObjectMapper objectMapper;

    @Override
    public boolean supports(ApplicationEvent event) {
        return event instanceof ManagerAssignedToProjectEvent;
    }

    @Override
    public Optional<NotificationContext> resolve(ManagerAssignedToProjectEvent event) {
        Optional<UserEntity> actorOpt = userRepo.findOneByUsername(event.getActorUsername());
        Optional<UserEntity> managerOpt = userRepo.findById(event.getManagerId());
        Optional<ProjectEntity> projectOpt = projectRepo.findById(event.getProjectId());

        if (actorOpt.isEmpty() || managerOpt.isEmpty() || projectOpt.isEmpty()) {
            return Optional.empty();
        }

        // --- Tạo navigationPayload ---
        ObjectNode payload = objectMapper.createObjectNode();
        ObjectNode params = objectMapper.createObjectNode();
        payload.put("action", "VIEW_PROJECT_DETAIL");
        params.put("projectId", event.getProjectId());
        payload.set("params", params);
        // --- Kết thúc tạo navigationPayload ---

        return Optional.of(NotificationContext.builder()
                .actor(actorOpt.get())
                .targetUser(managerOpt.get()) // Người nhận thông báo là manager
                .additionalData(Map.of("project", projectOpt.get()))
                .navigationPayload(payload)
                .build());
    }
}