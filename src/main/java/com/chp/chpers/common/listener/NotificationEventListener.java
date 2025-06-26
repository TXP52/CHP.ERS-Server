package com.chp.chpers.common.listener;


import com.chp.chpers.common.event.cache.RoleAssignedEvent;
import com.chp.chpers.common.event.notification.ApprovalRequestCreatedEvent;
import com.chp.chpers.common.event.notification.CompanyCreatedEvent;
import com.chp.chpers.entity.ApprovalRequestEntity;
import com.chp.chpers.entity.NotificationTemplateEntity;
import com.chp.chpers.entity.UserEntity;
import com.chp.chpers.repository.ApprovalRequestRepository;
import com.chp.chpers.repository.NotificationTemplateRepository;
import com.chp.chpers.service.EmailService;
import com.chp.chpers.service.EmailTemplateService;
import com.chp.chpers.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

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
    private final EmailService emailService;
    private final EmailTemplateService emailTemplateService;
    private final ApprovalRequestRepository approvalRepo;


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


    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handleApprovalRequestCreated(ApprovalRequestCreatedEvent event) {
        // <<< SỬA ĐỔI: SỬ DỤNG PHƯƠNG THỨC MỚI >>>
        ApprovalRequestEntity request = approvalRepo.findByIdWithAssigneeRoles(event.getRequestId())
                .orElse(null);

        // Logic còn lại giữ nguyên
        if (request == null) {
            log.error("Could not find ApprovalRequest with ID: {}. Cannot send notification.", event.getRequestId());
            return;
        }

        log.info("Received ApprovalRequestCreatedEvent for request ID: {}. Preparing to send email.", request.getId());

        Set<UserEntity> recipients = new HashSet<>();
        // Bây giờ, việc truy cập này sẽ an toàn vì assigneeRoles đã được tải
        request.getAssigneeRoles().forEach(role -> recipients.addAll(role.getUsers()));

        if (recipients.isEmpty()) {
            log.warn("No recipients found for approval request ID: {}. No email will be sent.", request.getId());
            return;
        }

        final String subject = "[CHP-ERS] Yêu cầu phê duyệt mới: " + request.getDescription();
        final String ctaLink = "https://chp-ers.io.vn/approvals/pending";
        final String ctaText = "Xem yêu cầu";

        for (UserEntity user : recipients) {
            if (user.getEmail() != null && !user.getEmail().isBlank()) {
                String message = String.format(
                        "Chào %s,<br/><br/>Bạn có một yêu cầu phê duyệt mới từ <b>%s</b> đang chờ xử lý."
                                + "<br/><b>Nội dung:</b> %s",
                        user.getUsername(),
                        request.getRequesterUsername(),
                        request.getDescription()
                );

                String htmlContent = emailTemplateService.generateNotificationHtml(subject, message, ctaLink, ctaText);
                emailService.sendEmail(user.getEmail(), subject, htmlContent);
            } else {
                log.warn("User {} (ID: {}) does not have an email address. Cannot send approval notification.", user.getUsername(), user.getId());
            }
        }
        log.info("Sent {} email notifications for approval request ID: {}", recipients.size(), request.getId());
    }

}

