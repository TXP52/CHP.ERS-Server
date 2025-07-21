package com.chp.chpers.common.notification.resolver.user;

import com.chp.chpers.common.event.user.UserProfileUpdatedEvent;
import com.chp.chpers.common.notification.NotificationEventContextResolver;
import com.chp.chpers.entity.UserEntity;
import com.chp.chpers.repository.UserRepository;
import com.chp.chpers.util.NotificationContext;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEvent;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
@RequiredArgsConstructor
public class UserProfileUpdatedEventResolver implements NotificationEventContextResolver<UserProfileUpdatedEvent> {

    private final UserRepository userRepo;

    @Override
    public boolean supports(ApplicationEvent event) {
        return event instanceof UserProfileUpdatedEvent;
    }

    @Override
    public Optional<NotificationContext> resolve(UserProfileUpdatedEvent event) {
        // Lấy đầy đủ thông tin từ các ID trong event
        UserEntity targetUser = userRepo.findById(event.getUpdatedUserId()).orElse(null);
        UserEntity actor = userRepo.findOneByUsername(event.getActorUsername()).orElse(null);

        if (targetUser == null || actor == null) {
            return Optional.empty(); // Không tạo context nếu thiếu thông tin
        }

        return Optional.of(NotificationContext.builder()
                .actor(actor)
                .targetUser(targetUser)
                .build());
    }
}