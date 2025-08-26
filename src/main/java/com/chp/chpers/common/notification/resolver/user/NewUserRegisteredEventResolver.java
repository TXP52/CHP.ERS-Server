package com.chp.chpers.common.notification.resolver.user;

import com.chp.chpers.common.event.user.NewUserRegisteredEvent;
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
public class NewUserRegisteredEventResolver implements NotificationEventContextResolver<NewUserRegisteredEvent> {

    private final UserRepository userRepo;
    private final ObjectMapper objectMapper;

    @Override
    public boolean supports(ApplicationEvent event) {
        return event instanceof NewUserRegisteredEvent;
    }

    @Override
    public Optional<NotificationContext> resolve(NewUserRegisteredEvent event) {
        Optional<UserEntity> newUserOpt = userRepo.findById(event.getNewUserId());

        if (newUserOpt.isEmpty()) {
            return Optional.empty();
        }

        UserEntity newUser = newUserOpt.get();

        ObjectNode payload = objectMapper.createObjectNode();
        ObjectNode params = objectMapper.createObjectNode();
        payload.put("action", "VIEW_USER_PROFILE");
        params.put("userId", newUser.getId());
        payload.set("params", params);

        return Optional.of(NotificationContext.builder()
                .actor(newUser)
                .targetUser(null)
                .additionalData(Map.of("user", newUser))
                .navigationPayload(payload)
                .build());
    }
}