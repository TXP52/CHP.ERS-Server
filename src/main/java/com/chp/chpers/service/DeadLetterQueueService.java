package com.chp.chpers.service;

import com.chp.chpers.entity.FailedApprovalEventEntity;
import com.chp.chpers.model.PaginatedResponse;
import org.springframework.data.domain.Pageable;

public interface DeadLetterQueueService {

    PaginatedResponse<FailedApprovalEventEntity> listFailedEvents(Pageable pageable);

    void retryFailedEvent(Long failedEventId);

    void markAsResolved(Long failedEventId);
}