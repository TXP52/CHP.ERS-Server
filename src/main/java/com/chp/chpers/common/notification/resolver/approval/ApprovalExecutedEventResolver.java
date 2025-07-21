package com.chp.chpers.common.notification.resolver.approval;

import com.chp.chpers.common.event.approval.ApprovalExecutedEvent;
import com.chp.chpers.common.notification.NotificationEventContextResolver;
import com.chp.chpers.entity.ApprovalRequestEntity;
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
public class ApprovalExecutedEventResolver implements NotificationEventContextResolver<ApprovalExecutedEvent> {

    private final ApprovalRequestRepository approvalRepo;
    private final UserRepository userRepo;

    @Override
    public boolean supports(ApplicationEvent event) {
        return event instanceof ApprovalExecutedEvent;
    }

    @Override
    public Optional<NotificationContext> resolve(ApprovalExecutedEvent event) {
        // Lấy thông tin yêu cầu phê duyệt từ sự kiện
        ApprovalRequestEntity request = event.getRequest();

        // Lấy thông tin người phê duyệt (actor) và người yêu cầu (targetUser)
        Optional<UserEntity> actorOpt = userRepo.findById(request.getProcessedById());
        Optional<UserEntity> targetUserOpt = userRepo.findById(request.getRequesterId());

        if (actorOpt.isEmpty() || targetUserOpt.isEmpty()) {
            return Optional.empty(); // Không tạo thông báo nếu thiếu thông tin
        }

        // Tạo ngữ cảnh thông báo
        return Optional.of(NotificationContext.builder()
                .actor(actorOpt.get()) // Người phê duyệt
                .targetUser(targetUserOpt.get()) // Người gửi yêu cầu
                .additionalData(Map.of("request", request))
                .build());
    }
}