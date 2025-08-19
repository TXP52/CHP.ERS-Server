// File: src/main/java/com/chp/chpers/common/notification/resolver/project/ProjectInfoUpdatedEventResolver.java
package com.chp.chpers.common.notification.resolver.project;

import com.chp.chpers.common.event.project.ProjectInfoUpdatedEvent;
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
public class ProjectInfoUpdatedEventResolver implements NotificationEventContextResolver<ProjectInfoUpdatedEvent> {

    private final UserRepository userRepo;
    private final ProjectRepository projectRepo;
    private final ObjectMapper objectMapper;

    @Override
    public boolean supports(ApplicationEvent event) {
        return event instanceof ProjectInfoUpdatedEvent;
    }

    @Override
    public Optional<NotificationContext> resolve(ProjectInfoUpdatedEvent event) {
        Optional<UserEntity> actorOpt = userRepo.findOneByUsername(event.getActorUsername());
        Optional<ProjectEntity> projectOpt = projectRepo.findById(event.getProjectId());

        if (projectOpt.isEmpty() || actorOpt.isEmpty()) {
            return Optional.empty();
        }

        ObjectNode payload = objectMapper.createObjectNode();
        ObjectNode params = objectMapper.createObjectNode();
        payload.put("action", "VIEW_PROJECT_DETAIL");
        params.put("projectId", event.getProjectId());
        payload.set("params", params);

        return Optional.of(NotificationContext.builder()
                .actor(actorOpt.get())
                .targetUser(null)
                .additionalData(Map.of("project", projectOpt.get()))
                .navigationPayload(payload)
                .build());
    }
}