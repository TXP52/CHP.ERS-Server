package com.chp.chpers.mapper;

import com.chp.chpers.dto.notification.NotificationListResponse;
import com.chp.chpers.entity.NotificationEntity;
import javax.annotation.processing.Generated;
import org.springframework.stereotype.Component;

@Generated(
    value = "org.mapstruct.ap.MappingProcessor",
    date = "2025-03-17T17:57:42+0700",
    comments = "version: 1.5.5.Final, compiler: javac, environment: Java 22.0.1 (Oracle Corporation)"
)
@Component
public class NotificationMapperImpl implements NotificationMapper {

    @Override
    public NotificationListResponse toNotificationListResponse(NotificationEntity notificationEntity) {
        if ( notificationEntity == null ) {
            return null;
        }

        NotificationListResponse.NotificationListResponseBuilder notificationListResponse = NotificationListResponse.builder();

        notificationListResponse.id( notificationEntity.getId() );
        notificationListResponse.title( notificationEntity.getTitle() );
        notificationListResponse.content( notificationEntity.getContent() );
        notificationListResponse.type( notificationEntity.getType() );
        notificationListResponse.link( notificationEntity.getLink() );
        notificationListResponse.created( notificationEntity.getCreated() );

        return notificationListResponse.build();
    }
}
