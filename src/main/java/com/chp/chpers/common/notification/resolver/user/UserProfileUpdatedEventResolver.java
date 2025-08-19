// File: src/main/java/com/chp/chpers/common/notification/resolver/user/UserProfileUpdatedEventResolver.java
package com.chp.chpers.common.notification.resolver.user;

import com.chp.chpers.common.event.user.UserProfileUpdatedEvent;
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
public class UserProfileUpdatedEventResolver implements NotificationEventContextResolver<UserProfileUpdatedEvent> {

    private final UserRepository userRepo;
    private final ObjectMapper objectMapper;

    @Override
    public boolean supports(ApplicationEvent event) {
        return event instanceof UserProfileUpdatedEvent;
    }

    @Override
    public Optional<NotificationContext> resolve(UserProfileUpdatedEvent event) {
        Optional<UserEntity> actorOpt = userRepo.findOneByUsername(event.getActorUsername());
        Optional<UserEntity> targetUserOpt = userRepo.findById(event.getUpdatedUserId());

        if (actorOpt.isEmpty() || targetUserOpt.isEmpty()) {
            return Optional.empty();
        }

        if (actorOpt.get().getId().equals(targetUserOpt.get().getId())) {
            return Optional.empty();
        }

        ObjectNode payload = objectMapper.createObjectNode();
        ObjectNode params = objectMapper.createObjectNode();
        payload.put("action", "VIEW_USER_PROFILE");
        params.put("userId", event.getUpdatedUserId());
        payload.set("params", params);

        return Optional.of(NotificationContext.builder()
                .actor(actorOpt.get())
                .targetUser(targetUserOpt.get())
                .additionalData(Map.of("user", targetUserOpt.get()))
                .navigationPayload(payload)
                .build());
    }
}