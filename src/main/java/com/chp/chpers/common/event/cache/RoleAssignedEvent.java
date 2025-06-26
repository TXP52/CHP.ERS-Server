package com.chp.chpers.common.event.cache;

import lombok.Getter;
import org.springframework.context.ApplicationEvent;

/**
 * Sự kiện được bắn ra khi một vai trò được gán cho người dùng.
 */
@Getter
public class RoleAssignedEvent extends ApplicationEvent {
    private final Integer targetUserId;
    private final Integer roleId;
    private final String actorUsername; // Tên người thực hiện hành động

    public RoleAssignedEvent(Object source, Integer targetUserId, Integer roleId, String actorUsername) {
        super(source);
        this.targetUserId = targetUserId;
        this.roleId = roleId;
        this.actorUsername = actorUsername;
    }
}

