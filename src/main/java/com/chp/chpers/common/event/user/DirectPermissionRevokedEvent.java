package com.chp.chpers.common.event.user;

import lombok.Getter;
import org.springframework.context.ApplicationEvent;

@Getter
public class DirectPermissionRevokedEvent extends ApplicationEvent {
    private final Integer targetUserId;
    private final Integer permissionId;
    private final String actorUsername;

    public DirectPermissionRevokedEvent(Object source, Integer targetUserId, Integer permissionId, String actorUsername) {
        super(source);
        this.targetUserId = targetUserId;
        this.permissionId = permissionId;
        this.actorUsername = actorUsername;
    }
}
