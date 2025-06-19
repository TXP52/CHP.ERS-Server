package com.chp.chpers.controller;

import com.chp.chpers.common.dto.APIResponse;
import com.chp.chpers.dto.NotificationDTO;
import com.chp.chpers.model.PaginatedResponse;
import com.chp.chpers.service.NotificationService;
import com.chp.chpers.util.CommonUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@Tag(name = "Thông báo", description = "API quản lý thông báo")
public class NotificationController {

    private final NotificationService notificationService;

    @GetMapping("/me/notifications")
    @Operation(summary = "Lấy danh sách thông báo cho người dùng hiện tại")
    public ResponseEntity<APIResponse<PaginatedResponse<NotificationDTO.NotificationItem>>> getMyNotifications(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {

        Integer currentUserId = CommonUtils.getCurrentUserId();
        Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        PaginatedResponse<NotificationDTO.NotificationItem> response = notificationService.getNotificationsForUser(currentUserId, pageable);
        return APIResponse.build(response);
    }

    @PostMapping("/notifications/{id}/read")
    @Operation(summary = "Đánh dấu một thông báo là đã đọc")
    public ResponseEntity<APIResponse<Void>> markAsRead(@PathVariable Long id) {
        Integer currentUserId = CommonUtils.getCurrentUserId();
        notificationService.markAsRead(currentUserId, id);
        return APIResponse.build(null);
    }

    @GetMapping("/me/notifications/unread-count")
    @Operation(summary = "Đếm số thông báo chưa đọc")
    public ResponseEntity<APIResponse<Long>> countUnread() {
        Integer currentUserId = CommonUtils.getCurrentUserId();
        long count = notificationService.countUnreadNotifications(currentUserId);
        return APIResponse.build(count);
    }

    @PostMapping("/admin/notifications")
    // Thêm annotation phân quyền, ví dụ: @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Admin tạo thông báo thủ công")
    public ResponseEntity<APIResponse<Void>> createManualNotification(
            @Valid @RequestBody NotificationDTO.ManualCreateRequest request) {
        notificationService.createManualNotification(request);
        return APIResponse.build(null);
    }
}