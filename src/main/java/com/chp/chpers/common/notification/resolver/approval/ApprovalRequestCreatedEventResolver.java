package com.chp.chpers.common.notification.resolver.approval;

import com.chp.chpers.common.event.notification.ApprovalRequestCreatedEvent;
import com.chp.chpers.common.notification.NotificationEventContextResolver;
import com.chp.chpers.entity.UserEntity;
import com.chp.chpers.repository.ApprovalRequestRepository;
import com.chp.chpers.repository.UserRepository;
import com.chp.chpers.util.NotificationContext;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEvent;
import org.springframework.stereotype.Component;
import java.util.Map;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class ApprovalRequestCreatedEventResolver implements NotificationEventContextResolver<ApprovalRequestCreatedEvent> {

    private final ApprovalRequestRepository approvalRepo;
    private final UserRepository userRepo;

    @Override
    public boolean supports(ApplicationEvent event) {
        return event instanceof ApprovalRequestCreatedEvent;
    }

    @Override
    public Optional<NotificationContext> resolve(ApprovalRequestCreatedEvent event) {
        return approvalRepo.findByIdWithAssigneeRoles(event.getRequestId())
                .map(request -> {
                    UserEntity requester = userRepo.findById(request.getRequesterId()).orElse(null);
                    return NotificationContext.builder()
                            .actor(requester)
                            .additionalData(Map.of("request", request))
                            .build();
                });
    }
}