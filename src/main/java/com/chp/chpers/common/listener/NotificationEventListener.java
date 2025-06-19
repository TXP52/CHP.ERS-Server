package com.chp.chpers.common.listener;


import com.chp.chpers.entity.NotificationTemplateEntity;
import com.chp.chpers.common.event.CompanyCreatedEvent;
import com.chp.chpers.common.event.RoleAssignedEvent;
import com.chp.chpers.repository.NotificationTemplateRepository;
import com.chp.chpers.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Component này chịu trách nhiệm lắng nghe các sự kiện nghiệp vụ
 * và kích hoạt NotificationService để xử lý.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class NotificationEventListener {

    private final NotificationTemplateRepository templateRepository;
    private final NotificationService notificationService;

    /**
     * Lắng nghe sự kiện khi một vai trò được gán cho người dùng.
     */
    @EventListener
    @Async // Chạy bất đồng bộ để không làm chậm luồng nghiệp vụ chính
    public void handleRoleAssignedEvent(RoleAssignedEvent event) {
        log.info("Received RoleAssignedEvent for user ID: {}", event.getTargetUserId());
        try {
            List<NotificationTemplateEntity> templates = templateRepository.findByEventTypeAndIsActiveTrue("ROLE_ASSIGNED");
            if (templates.isEmpty()) {
                log.warn("No active notification template found for event type: ROLE_ASSIGNED");
                return;
            }
            for (NotificationTemplateEntity template : templates) {
                notificationService.processAndSend(template, event);
            }
        } catch (Exception e) {
            log.error("Error processing RoleAssignedEvent for user ID: {}", event.getTargetUserId(), e);
        }
    }

    /**
     * Lắng nghe sự kiện khi một công ty mới được tạo.
     */
    @EventListener
    @Async
    public void handleCompanyCreatedEvent(CompanyCreatedEvent event) {
        log.info("Received CompanyCreatedEvent for company: {}", event.getCompanyName());
        try {
            List<NotificationTemplateEntity> templates = templateRepository.findByEventTypeAndIsActiveTrue("COMPANY_CREATED");
            if (templates.isEmpty()) {
                log.warn("No active notification template found for event type: COMPANY_CREATED");
                return;
            }
            for (NotificationTemplateEntity template : templates) {
                notificationService.processAndSend(template, event);
            }
        } catch (Exception e) {
            log.error("Error processing CompanyCreatedEvent for company: {}", event.getCompanyName(), e);
        }
    }

    // === THÊM CÁC PHƯƠNG THỨC @EventListener KHÁC Ở ĐÂY CHO CÁC SỰ KIỆN KHÁC ===
    // @EventListener
    // public void handleContractApprovedEvent(ContractApprovedEvent event) { ... }
}

