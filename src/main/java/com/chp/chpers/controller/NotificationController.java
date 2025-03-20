package com.chp.chpers.controller;


import com.chp.chpers.common.dto.APIResponse;
import com.chp.chpers.dto.notification.NotificationListResponse;
import com.chp.chpers.model.PaginatedResponse;
import com.chp.chpers.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RequiredArgsConstructor
@RestController
@RequestMapping("/api/notifications/user")

public class NotificationController {

    private final NotificationService notificationService;


    @GetMapping(produces = "application/json")
    public ResponseEntity<APIResponse<PaginatedResponse<NotificationListResponse>>> getAllNotifications(
            @RequestParam(defaultValue = "0") Integer page,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(defaultValue = "created") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir,
            // Thêm filter theo type và trạng thái chưa đọc (unread = true nghĩa là chưa đọc)
            @RequestParam(required = false) Integer type,
            @RequestParam(required = false) Boolean unread) {
        PaginatedResponse<NotificationListResponse> response =
                notificationService.getNotifications(page, size, sortBy, sortDir, type, unread);
        return APIResponse.build(response);
    }

    // API mới: Đếm số thông báo chưa đọc cho user
    @GetMapping(path = "/unread", produces = "application/json")
    public ResponseEntity<APIResponse<Long>> getUnreadCount() {

        Long count = notificationService.getUnreadCount();
        return APIResponse.build(count);
    }

    // API mới: Đánh dấu thông báo đã đọc all
    @PutMapping(path = "/readAll", produces = "application/json")
    public ResponseEntity<APIResponse<String>> markAllAsRead() {
        notificationService.markAllAsRead();
        return APIResponse.build("Đánh dấu tất cả thông báo đã đọc thành công");
    }



}
