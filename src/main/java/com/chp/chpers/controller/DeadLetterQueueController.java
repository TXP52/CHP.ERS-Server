package com.chp.chpers.controller;

import com.chp.chpers.common.dto.APIResponse;
import com.chp.chpers.config.security.authz.annotations.resources.DeadLetterQueuePermissions; // Import mới
import com.chp.chpers.entity.FailedApprovalEventEntity;
import com.chp.chpers.model.PaginatedResponse;
import com.chp.chpers.service.DeadLetterQueueService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/admin/dead-letter-queue")
@RequiredArgsConstructor
@Tag(name = "Admin - Dead Letter Queue", description = "APIs quản lý các sự kiện phê duyệt bị lỗi")
public class DeadLetterQueueController {

    private final DeadLetterQueueService dlqService;

    @GetMapping
    @Operation(summary = "Xem danh sách các sự kiện phê duyệt bị lỗi")
    @DeadLetterQueuePermissions.CanRead
    public ResponseEntity<APIResponse<PaginatedResponse<FailedApprovalEventEntity>>> listFailedEvents(Pageable pageable) {
        PaginatedResponse<FailedApprovalEventEntity> response = dlqService.listFailedEvents(pageable);
        return APIResponse.build(response);
    }

    @PostMapping("/{id}/retry")
    @Operation(summary = "Thử thực thi lại một sự kiện bị lỗi")
    @DeadLetterQueuePermissions.CanUpdate // Retry được xem là một hành động "update"
    public ResponseEntity<APIResponse<String>> retryEvent(@PathVariable("id") Long failedEventId) {
        dlqService.retryFailedEvent(failedEventId);
        return APIResponse.build("Đã gửi yêu cầu thực thi lại sự kiện.");
    }

    @PostMapping("/{id}/resolve")
    @Operation(summary = "Đánh dấu một sự kiện lỗi là đã được xử lý (xóa khỏi hàng đợi)")
    @DeadLetterQueuePermissions.CanUpdate // Resolve cũng được xem là một hành động "update"
    public ResponseEntity<APIResponse<String>> resolveEvent(@PathVariable("id") Long failedEventId) {
        dlqService.markAsResolved(failedEventId);
        return APIResponse.build("Đã đánh dấu sự kiện là đã xử lý.");
    }
}