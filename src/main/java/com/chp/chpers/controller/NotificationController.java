package com.chp.chpers.controller;

import com.chp.chpers.common.dto.APIResponse;
import com.chp.chpers.config.security.authz.annotations.resources.NotificationPermissions; // Import mới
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
@RequestMapping("/notifications")
@RequiredArgsConstructor
@Tag(name = "Quản lý Thông báo", description = "API quản lý thông báo cho người dùng")
public class NotificationController {

    private final NotificationService notificationService;

    @GetMapping
    @Operation(summary = "Lấy danh sách thông báo cho người dùng hiện tại")
    // Không cần quyền cụ thể, vì service đã tự lọc theo ID của người dùng đăng nhập
    public ResponseEntity<APIResponse<PaginatedResponse<NotificationDTO.NotificationItem>>> getMyNotifications(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {

        Integer currentUserId = CommonUtils.getCurrentUserId();
        Pageable pageable = PageRequest.of(page, size);

        PaginatedResponse<NotificationDTO.NotificationItem> response = notificationService.getNotificationsForUser(currentUserId, pageable);
        return APIResponse.build(response);
    }

    @PostMapping("/{id}/read")
    @Operation(summary = "Đánh dấu một thông báo là đã đọc")
    // Không cần quyền cụ thể, service sẽ kiểm tra xem thông báo có thuộc về người dùng không
    public ResponseEntity<APIResponse<Void>> markAsRead(@PathVariable Long id) {
        Integer currentUserId = CommonUtils.getCurrentUserId();
        notificationService.markAsRead(currentUserId, id);
        return APIResponse.build(null);
    }

    @GetMapping("/unread-count")
    @Operation(summary = "Đếm số thông báo chưa đọc của người dùng hiện tại")
    // Không cần quyền cụ thể
    public ResponseEntity<APIResponse<Long>> countUnread() {
        Integer currentUserId = CommonUtils.getCurrentUserId();
        long count = notificationService.countUnreadNotifications(currentUserId);
        return APIResponse.build(count);
    }

    @PostMapping("/create")
    @Operation(summary = "Tạo thông báo thủ công cho người dùng/nhóm người dùng")
    @NotificationPermissions.CanCreate
    public ResponseEntity<APIResponse<Void>> createManualNotification(
            @Valid @RequestBody NotificationDTO.ManualCreateRequest request) {
        notificationService.createManualNotification(request);
        return APIResponse.build(null, "Tạo thông báo thành công.");
    }

    @PutMapping("/{id}")
    @Operation(summary = "Cập nhật thông báo")
    @NotificationPermissions.CanUpdate
    public ResponseEntity<APIResponse<Void>> updateNotification(
            @PathVariable Integer id,
            @Valid @RequestBody NotificationDTO.UpdateNotificationRequest request) {
        notificationService.updateNotification(id, request);
        return APIResponse.build(null, "Cập nhật thông báo thành công.");
    }

    @DeleteMapping("/admin/{id}")
    @Operation(summary = "Xóa một thông báo")
    @NotificationPermissions.CanDelete
    public ResponseEntity<APIResponse<Void>> deleteNotificationForAdmin(@PathVariable Integer id) {
        notificationService.deleteNotificationForAdmin(id);
        return APIResponse.build(null, "Xóa thông báo thành công.");
    }
}