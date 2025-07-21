package com.chp.chpers.common.event.user;

import lombok.Getter;
import org.springframework.context.ApplicationEvent;

/**
 * Sự kiện được phát ra sau khi thông tin cá nhân của người dùng được cập nhật thành công.
 */
@Getter
public class UserProfileUpdatedEvent extends ApplicationEvent {

    private final Integer updatedUserId; // ID của người dùng được cập nhật
    private final String actorUsername;  // Username của người thực hiện cập nhật

    public UserProfileUpdatedEvent(Object source, Integer updatedUserId, String actorUsername) {
        super(source);
        this.updatedUserId = updatedUserId;
        this.actorUsername = actorUsername;
    }
}