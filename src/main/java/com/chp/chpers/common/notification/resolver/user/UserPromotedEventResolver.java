package com.chp.chpers.common.notification.resolver.user;

import com.chp.chpers.common.event.user.UserPromotedEvent;
import com.chp.chpers.common.notification.NotificationEventContextResolver;
import com.chp.chpers.entity.UserEntity;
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
public class UserPromotedEventResolver implements NotificationEventContextResolver<UserPromotedEvent> {

    private final UserRepository userRepo;
    private final ObjectMapper objectMapper;

    @Override
    public boolean supports(ApplicationEvent event) {
        return event instanceof UserPromotedEvent;
    }

    @Override
    public Optional<NotificationContext> resolve(UserPromotedEvent event) {
        Optional<UserEntity> actorOpt = userRepo.findOneByUsername(event.getActorUsername());
        Optional<UserEntity> targetUserOpt = userRepo.findById(event.getTargetUserId());

        if (actorOpt.isEmpty() || targetUserOpt.isEmpty()) {
            return Optional.empty();
        }

        ObjectNode payload = objectMapper.createObjectNode();
        ObjectNode params = objectMapper.createObjectNode();

        switch (event.getEntityType()) {
            case "COMPANY":
                payload.put("action", "VIEW_COMPANY_DETAIL");
                params.put("companyId", event.getEntityId());
                break;
            case "DEPARTMENT":
                payload.put("action", "VIEW_DEPARTMENT_DETAIL");
                params.put("departmentId", event.getEntityId());
                break;
            case "PROJECT":
                payload.put("action", "VIEW_PROJECT_DETAIL");
                params.put("projectId", event.getEntityId());
                break;
            default:
                payload.put("action", "VIEW_USER_PROFILE");
                params.put("userId", event.getTargetUserId());
                break;
        }
        payload.set("params", params);

        return Optional.of(NotificationContext.builder()
                .actor(actorOpt.get())
                .targetUser(targetUserOpt.get())
                .additionalData(Map.of(
                        "position", event.getPosition(),
                        "entityName", event.getEntityName()
                ))
                .navigationPayload(payload)
                .build());
    }
}