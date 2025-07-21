package com.chp.chpers.common.event.user;

import lombok.Getter;
import org.springframework.context.ApplicationEvent;

@Getter
public class RoleRevokedEvent extends ApplicationEvent {
    private final Integer targetUserId;
    private final Integer roleId;
    private final String actorUsername;

    public RoleRevokedEvent(Object source, Integer targetUserId, Integer roleId, String actorUsername) {
        super(source);
        this.targetUserId = targetUserId;
        this.roleId = roleId;
        this.actorUsername = actorUsername;
    }
}