package com.chp.chpers.common.notification.resolver.user;

import com.chp.chpers.common.event.user.DirectPermissionRevokedEvent;
import com.chp.chpers.common.notification.NotificationEventContextResolver;
import com.chp.chpers.entity.PermissionEntity;
import com.chp.chpers.entity.UserEntity;
import com.chp.chpers.repository.PermissionRepository;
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
public class DirectPermissionRevokedEventResolver implements NotificationEventContextResolver<DirectPermissionRevokedEvent> {

    private final UserRepository userRepo;
    private final PermissionRepository permRepo;
    private final ObjectMapper objectMapper;

    @Override
    public boolean supports(ApplicationEvent event) {
        return event instanceof DirectPermissionRevokedEvent;
    }

    @Override
    public Optional<NotificationContext> resolve(DirectPermissionRevokedEvent event) {
        UserEntity targetUser = userRepo.findById(event.getTargetUserId()).orElse(null);
        UserEntity actor = userRepo.findOneByUsername(event.getActorUsername()).orElse(null);
        PermissionEntity permission = permRepo.findById(event.getPermissionId()).orElse(null);

        if (targetUser == null || actor == null || permission == null) {
            return Optional.empty();
        }

        // --- Tạo navigationPayload ---
        ObjectNode payload = objectMapper.createObjectNode();
        ObjectNode params = objectMapper.createObjectNode();
        payload.put("action", "VIEW_USER_PERMISSIONS");
        params.put("userId", targetUser.getId());
        payload.set("params", params);
        // --- Kết thúc tạo navigationPayload ---

        return Optional.of(NotificationContext.builder()
                .actor(actor)
                .targetUser(targetUser)
                .additionalData(Map.of("permission", permission))
                .navigationPayload(payload) // <-- Gán payload vào context
                .build());
    }
}