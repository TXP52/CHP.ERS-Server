// File: src/main/java/com/chp/chpers/common/notification/resolver/project/ProjectMembershipChangedEventResolver.java
package com.chp.chpers.common.notification.resolver.project;

import com.chp.chpers.common.event.project.ProjectMembershipChangedEvent;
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
public class ProjectMembershipChangedEventResolver implements NotificationEventContextResolver<ProjectMembershipChangedEvent> {

    private final UserRepository userRepo;
    private final ProjectRepository projectRepo;
    private final ObjectMapper objectMapper;

    @Override
    public boolean supports(ApplicationEvent event) {
        return event instanceof ProjectMembershipChangedEvent;
    }

    @Override
    public Optional<NotificationContext> resolve(ProjectMembershipChangedEvent event) {
        Optional<UserEntity> actorOpt = userRepo.findOneByUsername(event.getActorUsername());
        Optional<UserEntity> targetUserOpt = userRepo.findById(event.getTargetUserId());
        Optional<ProjectEntity> projectOpt = projectRepo.findById(event.getProjectId());

        if (targetUserOpt.isEmpty() || projectOpt.isEmpty() || actorOpt.isEmpty()) { // Kiểm tra cả actorOpt
            return Optional.empty();
        }

        ObjectNode payload = objectMapper.createObjectNode();
        ObjectNode params = objectMapper.createObjectNode();
        payload.put("action", "VIEW_PROJECT_DETAIL");
        params.put("projectId", event.getProjectId());
        payload.set("params", params);

        return Optional.of(NotificationContext.builder()
                .actor(actorOpt.get())
                .targetUser(targetUserOpt.get())
                .additionalData(Map.of(
                        "project", projectOpt.get(),
                        "changeType", event.getChangeType().name(),
                        "newRole", event.getNewRole() != null ? event.getNewRole() : ""
                ))
                .navigationPayload(payload)
                .build());
    }
}