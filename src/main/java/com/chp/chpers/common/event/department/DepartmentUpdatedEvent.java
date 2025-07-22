package com.chp.chpers.common.event.department;

import lombok.Getter;
import org.springframework.context.ApplicationEvent;

@Getter
public class DepartmentUpdatedEvent extends ApplicationEvent {
    private final Integer departmentId;
    private final String actorUsername;

    public DepartmentUpdatedEvent(Object source, Integer departmentId, String actorUsername) {
        super(source);
        this.departmentId = departmentId;
        this.actorUsername = actorUsername;
    }
}