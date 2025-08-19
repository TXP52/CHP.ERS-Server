// File: src/main/java/com/chp/chpers/common/notification/resolver/user/UserSkillVerifiedEventResolver.java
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

    private final UserRepository userRepo;
    private final UserSkillRepository userSkillRepo;
    private final ObjectMapper objectMapper;

    @Override
    public boolean supports(ApplicationEvent event) {
        return event instanceof UserSkillVerifiedEvent;
    }

    @Override
    public Optional<NotificationContext> resolve(UserSkillVerifiedEvent event) {
        Optional<UserEntity> actorOpt = userRepo.findOneByUsername(event.getActorUsername());
        Optional<UserSkillEntity> userSkillOpt = userSkillRepo.findById(event.getUserSkillId());

        if (actorOpt.isEmpty() || userSkillOpt.isEmpty() || userSkillOpt.get().getUser() == null) {
            return Optional.empty();
        }

        UserEntity targetUser = userSkillOpt.get().getUser();

        if (actorOpt.get().getId().equals(targetUser.getId())) {
            return Optional.empty();
        }

        ObjectNode payload = objectMapper.createObjectNode();
        ObjectNode params = objectMapper.createObjectNode();
        payload.put("action", "VIEW_USER_SKILLS");
        params.put("userId", targetUser.getId());
        params.put("highlightSkillId", event.getUserSkillId());
        payload.set("params", params);

        return Optional.of(NotificationContext.builder()
                .actor(actorOpt.get())
                .targetUser(targetUser)
                .additionalData(Map.of("userSkill", userSkillOpt.get()))
                .navigationPayload(payload)
                .build());
    }
}