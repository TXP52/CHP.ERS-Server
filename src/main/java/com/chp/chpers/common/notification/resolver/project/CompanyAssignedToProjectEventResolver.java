package com.chp.chpers.common.notification.resolver.project;

import com.chp.chpers.common.event.project.CompanyAssignedToProjectEvent;
import com.chp.chpers.common.notification.NotificationEventContextResolver;
import com.chp.chpers.entity.CompanyEntity;
import com.chp.chpers.entity.ProjectEntity;
import com.chp.chpers.entity.UserEntity;
import com.chp.chpers.repository.CompanyRepository;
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
public class CompanyAssignedToProjectEventResolver implements NotificationEventContextResolver<CompanyAssignedToProjectEvent> {

    private final UserRepository userRepo;
    private final ProjectRepository projectRepo;
    private final CompanyRepository companyRepo;
    private final ObjectMapper objectMapper;

    @Override
    public boolean supports(ApplicationEvent event) {
        return event instanceof CompanyAssignedToProjectEvent;
    }

    @Override
    public Optional<NotificationContext> resolve(CompanyAssignedToProjectEvent event) {
        Optional<UserEntity> actorOpt = userRepo.findOneByUsername(event.getActorUsername());
        Optional<ProjectEntity> projectOpt = projectRepo.findById(event.getProjectId());
        Optional<CompanyEntity> companyOpt = companyRepo.findById(event.getCompanyId());

        if (actorOpt.isEmpty() || projectOpt.isEmpty() || companyOpt.isEmpty() || companyOpt.get().getDirector() == null) {
            return Optional.empty();
        }

        UserEntity companyDirector = companyOpt.get().getDirector();

        ObjectNode payload = objectMapper.createObjectNode();
        ObjectNode params = objectMapper.createObjectNode();
        payload.put("action", "VIEW_PROJECT_DETAIL");
        params.put("projectId", event.getProjectId());
        payload.set("params", params);

        return Optional.of(NotificationContext.builder()
                .actor(actorOpt.get())
                .targetUser(companyDirector)
                .additionalData(Map.of("project", projectOpt.get(), "company", companyOpt.get()))
                .navigationPayload(payload)
                .build());
    }
}