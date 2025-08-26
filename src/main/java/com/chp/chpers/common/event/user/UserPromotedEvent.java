package com.chp.chpers.common.event.user;

import lombok.Getter;
import org.springframework.context.ApplicationEvent;

@Getter
public class UserPromotedEvent extends ApplicationEvent {
    private final Integer targetUserId;
    private final String actorUsername;
    private final String position;
    private final String entityName;
    private final String entityType;
    private final Integer entityId;

    public UserPromotedEvent(Object source, Integer targetUserId, String actorUsername, String position, String entityName, String entityType, Integer entityId) {
        super(source);
        this.targetUserId = targetUserId;
        this.actorUsername = actorUsername;
        this.position = position;
        this.entityName = entityName;
        this.entityType = entityType;
        this.entityId = entityId;
    }
}