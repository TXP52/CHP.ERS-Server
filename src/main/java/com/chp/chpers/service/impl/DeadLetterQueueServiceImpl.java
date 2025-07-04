package com.chp.chpers.service.impl;

import com.chp.chpers.common.event.approval.ApprovalExecutedEvent;
import com.chp.chpers.common.exception.APIException;
import com.chp.chpers.entity.ApprovalRequestEntity;
import com.chp.chpers.entity.FailedApprovalEventEntity;
import com.chp.chpers.model.PaginatedResponse;
import com.chp.chpers.repository.ApprovalRequestRepository;
import com.chp.chpers.repository.FailedApprovalEventRepository;
import com.chp.chpers.service.DeadLetterQueueService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@Slf4j
@RequiredArgsConstructor
public class DeadLetterQueueServiceImpl implements DeadLetterQueueService {

    private final FailedApprovalEventRepository failedEventRepo;
    private final ApprovalRequestRepository approvalRepo;
    private final ApplicationEventPublisher eventPublisher;

    @Override
    public PaginatedResponse<FailedApprovalEventEntity> listFailedEvents(Pageable pageable) {
        Page<FailedApprovalEventEntity> page = failedEventRepo.findAll(pageable);
        return new PaginatedResponse<>(
                page.getContent(),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages()
        );
    }

    @Override
    @Transactional
    public void retryFailedEvent(Long failedEventId) {
        FailedApprovalEventEntity failedEvent = failedEventRepo.findById(failedEventId)
                .orElseThrow(() -> new APIException("Không tìm thấy sự kiện lỗi với ID: " + failedEventId));

        ApprovalRequestEntity originalRequest = approvalRepo.findById(failedEvent.getApprovalRequestId())
                .orElseThrow(() -> new APIException("Không tìm thấy yêu cầu phê duyệt gốc với ID: " + failedEvent.getApprovalRequestId()));

        log.info("Admin is retrying failed event ID: {}. Original approval request ID: {}", failedEventId, originalRequest.getId());

        // Cập nhật trạng thái của sự kiện lỗi
        failedEvent.setStatus("RETRYING");
        failedEvent.setRetryCount(failedEvent.getRetryCount() + 1);
        failedEvent.setUpdatedAt(LocalDateTime.now());
        failedEventRepo.save(failedEvent);

        try {
            // Phát lại sự kiện ApprovalExecutedEvent
            eventPublisher.publishEvent(new ApprovalExecutedEvent(this, originalRequest));

            // Nếu không có lỗi nào xảy ra, xóa bản ghi khỏi DLQ
            log.info("Retry successful for failed event ID: {}", failedEventId);
            failedEventRepo.delete(failedEvent);

        } catch (Exception e) {
            // Nếu retry vẫn lỗi, cập nhật lại thông tin lỗi
            log.error("Retry FAILED again for event ID: {}", failedEventId, e);
            failedEvent.setStatus("FAILED_PERMANENTLY");
            failedEvent.setErrorMessage("Retry failed: " + e.getMessage());
            failedEventRepo.save(failedEvent);
            throw new APIException("Thực thi lại sự kiện thất bại: " + e.getMessage());
        }
    }

    @Override
    @Transactional
    public void markAsResolved(Long failedEventId) {
        FailedApprovalEventEntity failedEvent = failedEventRepo.findById(failedEventId)
                .orElseThrow(() -> new APIException("Không tìm thấy sự kiện lỗi với ID: " + failedEventId));

        log.info("Admin manually marked failed event ID {} as resolved.", failedEventId);
        // Có thể chỉ xóa đi hoặc cập nhật trạng thái
        failedEventRepo.delete(failedEvent);
    }
}