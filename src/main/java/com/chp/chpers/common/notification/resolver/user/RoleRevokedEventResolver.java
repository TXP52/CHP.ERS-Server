package com.chp.chpers.common.notification.resolver.user;

import com.chp.chpers.common.event.user.RoleRevokedEvent;
import com.chp.chpers.common.notification.NotificationEventContextResolver;
import com.chp.chpers.entity.RoleEntity;
import com.chp.chpers.entity.UserEntity;
import com.chp.chpers.repository.RoleRepository;
import com.chp.chpers.repository.UserRepository;
import com.chp.chpers.util.NotificationContext;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEvent;
import org.springframework.stereotype.Component;
import java.util.Map;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class RoleRevokedEventResolver implements NotificationEventContextResolver<RoleRevokedEvent> {

    private final UserRepository userRepo;
    private final RoleRepository roleRepo;

    @Override
    public boolean supports(ApplicationEvent event) {
        return event instanceof RoleRevokedEvent;
    }

    @Override
    public Optional<NotificationContext> resolve(RoleRevokedEvent event) {
        UserEntity targetUser = userRepo.findById(event.getTargetUserId()).orElse(null);
        UserEntity actor = userRepo.findOneByUsername(event.getActorUsername()).orElse(null);
        RoleEntity role = roleRepo.findById(event.getRoleId()).orElse(null);

        if (targetUser == null || actor == null || role == null) {
            return Optional.empty();
        }

        return Optional.of(NotificationContext.builder()
                .actor(actor)
                .targetUser(targetUser)
                .additionalData(Map.of("role", role))
                .build());
    }
}