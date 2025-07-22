package com.chp.chpers.common.notification.resolver.user;

import com.chp.chpers.common.event.user.UserSkillVerifiedEvent;
import com.chp.chpers.common.notification.NotificationEventContextResolver;
import com.chp.chpers.entity.UserEntity;
import com.chp.chpers.entity.UserSkillEntity;
import com.chp.chpers.repository.UserRepository;
import com.chp.chpers.repository.UserSkillRepository;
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
public class UserSkillVerifiedEventResolver implements NotificationEventContextResolver<UserSkillVerifiedEvent> {

    private final UserSkillRepository userSkillRepo;
    private final UserRepository userRepo;
    private final ObjectMapper objectMapper; // Thêm dependency

    @Override
    public boolean supports(ApplicationEvent event) {
        return event instanceof UserSkillVerifiedEvent;
    }

    @Override
    public Optional<NotificationContext> resolve(UserSkillVerifiedEvent event) {
        return userSkillRepo.findById(event.getUserSkillId()).map(userSkill -> {
            UserEntity actor = userRepo.findOneByUsername(event.getActorUsername()).orElse(null);
            UserEntity targetUser = userSkill.getUser();

            if (actor == null || targetUser == null) {
                return null;
            }

            // --- Tạo navigationPayload ---
            ObjectNode payload = objectMapper.createObjectNode();
            ObjectNode params = objectMapper.createObjectNode();
            payload.put("action", "VIEW_USER_SKILLS");
            params.put("userId", targetUser.getId());
            params.put("highlightSkillId", userSkill.getId()); // Để highlight kỹ năng cụ thể trên UI
            payload.set("params", params);
            // --- Kết thúc tạo navigationPayload ---

            return NotificationContext.builder()
                    .actor(actor)
                    .targetUser(targetUser)
                    .additionalData(Map.of("userSkill", userSkill))
                    .navigationPayload(payload) // <-- Gán payload
                    .build();
        });
    }
}