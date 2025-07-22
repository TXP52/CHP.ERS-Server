package com.chp.chpers.common.event.user;

import lombok.Getter;
import org.springframework.context.ApplicationEvent;

import java.time.LocalDateTime;

@Getter
public class DirectPermissionAssignedEvent extends ApplicationEvent {
    private final Integer targetUserId;
    private final Integer permissionId;
    private final LocalDateTime expirationDate; // Có thể null
    private final String actorUsername;

    public DirectPermissionAssignedEvent(Object source, Integer targetUserId, Integer permissionId, LocalDateTime expirationDate, String actorUsername) {
        super(source);
        this.targetUserId = targetUserId;
        this.permissionId = permissionId;
        this.expirationDate = expirationDate;
        this.actorUsername = actorUsername;
    }
}