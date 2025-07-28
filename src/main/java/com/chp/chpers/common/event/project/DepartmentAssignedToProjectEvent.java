package com.chp.chpers.common.event.project;

import lombok.Getter;
import org.springframework.context.ApplicationEvent;

@Getter
public class DepartmentAssignedToProjectEvent extends ApplicationEvent {
    private final Integer projectId;
    private final Integer departmentId;
    private final String actorUsername;

    public DepartmentAssignedToProjectEvent(Object source, Integer projectId, Integer departmentId, String actorUsername) {
        super(source);
        this.projectId = projectId;
        this.departmentId = departmentId;
        this.actorUsername = actorUsername;
    }
}