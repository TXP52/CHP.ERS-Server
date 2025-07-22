package com.chp.chpers.service;

import com.chp.chpers.dto.NotificationDTO;
import com.chp.chpers.entity.NotificationTemplateEntity;
import com.chp.chpers.model.PaginatedResponse;
import com.chp.chpers.util.NotificationContext;
import org.springframework.context.ApplicationEvent;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface NotificationService {

    /**
     * Xử lý ngữ cảnh đã được phân giải và gửi đi thông báo.
     * @param context Ngữ cảnh chứa thông tin về sự kiện.
     * @param eventType Tên của lớp sự kiện.
     */
    void processAndSend(NotificationContext context, String eventType); // <<< SỬA CHỮ KÝ PHƯƠNG THỨC

    PaginatedResponse<NotificationDTO.NotificationItem> getNotificationsForUser(Integer userId, Boolean readStatus, Pageable pageable);


    // Đánh dấu đã đọc
    void markAsRead(Integer userId, Long notificationId);

    // Đếm số thông báo chưa đọc
    long countUnreadNotifications(Integer userId);

    // Tạo thông báo thủ công
    void createManualNotification(NotificationDTO.ManualCreateRequest request);

    // Cập nhật thông báo
    void updateNotification(Integer notificationId, NotificationDTO.UpdateNotificationRequest request);

    void deleteNotificationForAdmin(Integer notificationId);

    void markAsReadBatch(Integer userId, List<Long> ids);

    void markAllAsRead(Integer userId);

    PaginatedResponse<NotificationDTO.NotificationItem> searchAllNotifications(NotificationDTO.AdminNotificationFilterRequest filter);




}