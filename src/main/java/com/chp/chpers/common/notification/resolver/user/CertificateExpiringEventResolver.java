package com.chp.chpers.common.notification.resolver.user;


import com.chp.chpers.common.event.user.CertificateExpiringEvent;
import com.chp.chpers.common.notification.NotificationEventContextResolver;
import com.chp.chpers.entity.CertificateEntity;
import com.chp.chpers.entity.UserEntity;
import com.chp.chpers.repository.CertificateRepository;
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
public class CertificateExpiringEventResolver implements NotificationEventContextResolver<CertificateExpiringEvent> {

    private final CertificateRepository certificateRepo;
    private final ObjectMapper objectMapper; // Thêm dependency

    @Override
    public boolean supports(ApplicationEvent event) {
        return event instanceof CertificateExpiringEvent;
    }

    @Override
    public Optional<NotificationContext> resolve(CertificateExpiringEvent event) {
        return certificateRepo.findById(event.getCertificateId()).map(certificate -> {
            UserEntity targetUser = certificate.getUser();
            if (targetUser == null) {
                return null;
            }

            // --- Tạo navigationPayload ---
            ObjectNode payload = objectMapper.createObjectNode();
            ObjectNode params = objectMapper.createObjectNode();
            payload.put("action", "VIEW_CERTIFICATE_DETAIL");
            params.put("certificateId", certificate.getId());
            payload.set("params", params);
            // --- Kết thúc tạo navigationPayload ---

            return NotificationContext.builder()
                    .targetUser(targetUser)
                    .additionalData(Map.of(
                            "certificate", certificate,
                            "daysUntilExpiry", event.getDaysUntilExpiry()
                    ))
                    .navigationPayload(payload) // <-- Gán payload
                    .build();
        });
    }
}