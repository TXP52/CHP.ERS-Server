package com.chp.chpers.service;

import com.chp.chpers.dto.NotificationDTO;
import com.chp.chpers.entity.NotificationTemplateEntity;
import com.chp.chpers.model.PaginatedResponse;
import org.springframework.context.ApplicationEvent;
import org.springframework.data.domain.Pageable;

public interface NotificationService {

    // Xử lý sự kiện và gửi đi thông báo
    void processAndSend(NotificationTemplateEntity template, ApplicationEvent event);

    // Lấy thông báo cho người dùng
    PaginatedResponse<NotificationDTO.NotificationItem> getNotificationsForUser(Integer userId, Pageable pageable);

    // Đánh dấu đã đọc
    void markAsRead(Integer userId, Long notificationId);

    // Đếm số thông báo chưa đọc
    long countUnreadNotifications(Integer userId);

    // Tạo thông báo thủ công
    void createManualNotification(NotificationDTO.ManualCreateRequest request);
}