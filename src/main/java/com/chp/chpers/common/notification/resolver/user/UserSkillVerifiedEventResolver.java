package com.chp.chpers.common.notification.resolver.user;

import com.chp.chpers.common.event.user.UserSkillVerifiedEvent;
import com.chp.chpers.common.notification.NotificationEventContextResolver;
import com.chp.chpers.entity.UserEntity;
import com.chp.chpers.repository.UserRepository;
import com.chp.chpers.repository.UserSkillRepository;
import com.chp.chpers.util.NotificationContext;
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

            return NotificationContext.builder()
                    .actor(actor)
                    .targetUser(targetUser)
                    .additionalData(Map.of("userSkill", userSkill))
                    .build();
        });
    }
}