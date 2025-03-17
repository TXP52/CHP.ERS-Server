package com.chp.chpers.service;


import com.chp.chpers.dto.notification.NotificationListResponse;
import com.chp.chpers.model.PaginatedResponse;

public interface NotificationService {
    PaginatedResponse<NotificationListResponse> getNotifications(Integer page, Integer size, String sortBy, String sortDir, Integer type, Boolean unread);    Long getUnreadCount();

    void markAllAsRead();


}
