package com.chp.chpers.common.listener;

import com.chp.chpers.entity.NotificationTemplateEntity;
import com.chp.chpers.repository.NotificationTemplateRepository;
import com.chp.chpers.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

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
     * Phương thức chung để xử lý bất kỳ sự kiện nghiệp vụ nào được đăng ký trong template.
     * Nó sẽ chạy bất đồng bộ sau khi giao dịch chính đã được commit thành công.
     * @param event Sự kiện nghiệp vụ (ví dụ: RoleAssignedEvent, ApprovalRequestCreatedEvent, etc.).
     */
    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handleBusinessEvent(ApplicationEvent event) {
        String eventType = event.getClass().getSimpleName();
        log.info("Received event of type: {}. Looking for active notification templates.", eventType);

        try {
            // Tìm tất cả các template đang hoạt động cho loại sự kiện này
            List<NotificationTemplateEntity> templates = templateRepository.findByEventTypeAndIsActiveTrue(eventType);

            if (templates.isEmpty()) {
                log.warn("No active notification template found for event type: {}", eventType);
                return;
            }

            // Với mỗi template tìm được, gọi service để xử lý và gửi đi
            for (NotificationTemplateEntity template : templates) {
                notificationService.processAndSend(template, event);
            }
        } catch (Exception e) {
            log.error("Error processing event type {}: {}", eventType, e.getMessage(), e);
        }
    }
}
