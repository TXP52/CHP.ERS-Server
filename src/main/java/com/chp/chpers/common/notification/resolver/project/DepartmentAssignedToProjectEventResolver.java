// TẠO FILE MỚI: chp-cdc/chp-ers.server/CHP-CDC-CHP-ERS.Server-247c2deb06ad52226cef50be989619b3bf3b1415/src/main/java/com/chp/chpers/common/notification/resolver/project/DepartmentAssignedToProjectEventResolver.java
package com.chp.chpers.common.notification.resolver.project;

import com.chp.chpers.common.event.project.DepartmentAssignedToProjectEvent;
import com.chp.chpers.common.notification.NotificationEventContextResolver;
import com.chp.chpers.entity.DepartmentEntity;
import com.chp.chpers.entity.ProjectEntity;
import com.chp.chpers.entity.UserEntity;
import com.chp.chpers.repository.DepartmentRepository;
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
public class DepartmentAssignedToProjectEventResolver implements NotificationEventContextResolver<DepartmentAssignedToProjectEvent> {

    private final UserRepository userRepo;
    private final ProjectRepository projectRepo;
    private final DepartmentRepository deptRepo;
    private final ObjectMapper objectMapper;

    @Override
    public boolean supports(ApplicationEvent event) {
        return event instanceof DepartmentAssignedToProjectEvent;
    }

    @Override
    public Optional<NotificationContext> resolve(DepartmentAssignedToProjectEvent event) {
        Optional<UserEntity> actorOpt = userRepo.findOneByUsername(event.getActorUsername());
        Optional<ProjectEntity> projectOpt = projectRepo.findById(event.getProjectId());
        Optional<DepartmentEntity> deptOpt = deptRepo.findById(event.getDepartmentId());

        if (actorOpt.isEmpty() || projectOpt.isEmpty() || deptOpt.isEmpty() || deptOpt.get().getDepartmentHead() == null) {
            return Optional.empty();
        }

        UserEntity departmentHead = deptOpt.get().getDepartmentHead();

        ObjectNode payload = objectMapper.createObjectNode();
        ObjectNode params = objectMapper.createObjectNode();
        payload.put("action", "VIEW_PROJECT_DETAIL");
        params.put("projectId", event.getProjectId());
        payload.set("params", params);

        return Optional.of(NotificationContext.builder()
                .actor(actorOpt.get())
                .targetUser(departmentHead)
                .additionalData(Map.of("project", projectOpt.get(), "department", deptOpt.get()))
                .navigationPayload(payload)
                .build());
    }
}