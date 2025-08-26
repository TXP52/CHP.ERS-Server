package com.chp.chpers.common.notification.resolver.approval;

import com.chp.chpers.common.event.approval.ApprovalExecutedEvent;
import com.chp.chpers.common.notification.NotificationEventContextResolver;
import com.chp.chpers.entity.ApprovalRequestEntity;
import com.chp.chpers.entity.UserEntity;
import com.chp.chpers.repository.UserRepository;
import com.chp.chpers.util.NotificationContext;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEvent;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class ApprovalExecutedEventResolver implements NotificationEventContextResolver<ApprovalExecutedEvent> {

    private final UserRepository userRepo;
    private final ObjectMapper objectMapper;

    @Override
    public boolean supports(ApplicationEvent event) {
        return event instanceof ApprovalExecutedEvent;
    }

    @Override
    public Optional<NotificationContext> resolve(ApprovalExecutedEvent event) {
        ApprovalRequestEntity request = event.getRequest();
        Optional<UserEntity> actorOpt = userRepo.findById(request.getProcessedById());
        Optional<UserEntity> targetUserOpt = userRepo.findById(request.getRequesterId());

        if (actorOpt.isEmpty() || targetUserOpt.isEmpty()) {
            return Optional.empty();
        }

        // --- Bắt đầu logic tạo navigationPayload động ---
        ObjectNode payload = objectMapper.createObjectNode();
        ObjectNode params = objectMapper.createObjectNode();
        String requestType = request.getRequestType();

        if (requestType != null && requestType.startsWith("VERIFY_")) {
            // Đối với các yêu cầu xác minh, điều hướng đến hồ sơ của người dùng
            payload.put("action", "VIEW_USER_PROFILE");
            params.put("userId", request.getRequesterId());
        } else {
            // Giữ nguyên logic cũ cho các loại phê duyệt khác
            payload.put("action", "VIEW_APPROVAL_DETAIL");
            params.put("requestId", request.getId());
        }
        payload.set("params", params);
        // --- Kết thúc logic tạo navigationPayload động ---

        return Optional.of(NotificationContext.builder()
                .actor(actorOpt.get())
                .targetUser(targetUserOpt.get())
                .additionalData(Map.of("request", request))
                .navigationPayload(payload)
                .build());
    }
}