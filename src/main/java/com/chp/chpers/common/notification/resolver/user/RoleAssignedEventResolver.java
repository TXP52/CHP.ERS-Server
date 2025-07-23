package com.chp.chpers.common.notification.resolver.user;

import com.chp.chpers.common.event.cache.RoleAssignedEvent;
import com.chp.chpers.common.notification.NotificationEventContextResolver;
import com.chp.chpers.entity.RoleEntity;
import com.chp.chpers.entity.UserEntity;
import com.chp.chpers.repository.RoleRepository;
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
public class RoleAssignedEventResolver implements NotificationEventContextResolver<RoleAssignedEvent> {

    private final UserRepository userRepo;
    private final RoleRepository roleRepo;
    private final ObjectMapper objectMapper;

    @Override
    public boolean supports(ApplicationEvent event) {
        return event instanceof RoleAssignedEvent;
    }

    @Override
    public Optional<NotificationContext> resolve(RoleAssignedEvent event) {
        UserEntity targetUser = userRepo.findById(event.getTargetUserId()).orElse(null);
        UserEntity actor = userRepo.findOneByUsername(event.getActorUsername()).orElse(null);
        RoleEntity role = roleRepo.findById(event.getRoleId()).orElse(null);

        if (targetUser == null || actor == null || role == null) {
            return Optional.empty();
        }

        // --- Tạo navigationPayload ---
        ObjectNode payload = objectMapper.createObjectNode();
        ObjectNode params = objectMapper.createObjectNode();
        payload.put("action", "VIEW_USER_PROFILE");
        params.put("userId", targetUser.getId());
        payload.set("params", params);
        // --- Kết thúc tạo navigationPayload ---

        return Optional.of(NotificationContext.builder()
                .actor(actor)
                .targetUser(targetUser)
                .additionalData(Map.of("role", role))
                .navigationPayload(payload) // <-- Gán payload vào context
                .build());
    }
}