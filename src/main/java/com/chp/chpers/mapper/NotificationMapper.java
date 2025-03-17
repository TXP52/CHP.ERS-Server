package com.chp.chpers.mapper;


import com.chp.chpers.dto.notification.NotificationListResponse;
import com.chp.chpers.entity.NotificationEntity;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface NotificationMapper {

    NotificationListResponse toNotificationListResponse(NotificationEntity notificationEntity);

}

