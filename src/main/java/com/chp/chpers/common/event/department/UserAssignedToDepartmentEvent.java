package com.chp.chpers.common.event.department;

import lombok.Getter;
import org.springframework.context.ApplicationEvent;

@Getter
public class UserAssignedToDepartmentEvent extends ApplicationEvent {
    private final Integer targetUserId;
    private final Integer departmentId;
    private final String actorUsername;

    public UserAssignedToDepartmentEvent(Object source, Integer targetUserId, Integer departmentId, String actorUsername) {
        super(source);
        this.targetUserId = targetUserId;
        this.departmentId = departmentId;
        this.actorUsername = actorUsername;
    }
}