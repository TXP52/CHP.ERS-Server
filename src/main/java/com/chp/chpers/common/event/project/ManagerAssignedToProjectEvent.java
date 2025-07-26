package com.chp.chpers.common.event.project;

import lombok.Getter;
import org.springframework.context.ApplicationEvent;

/**
 * Sự kiện được phát ra khi một dự án mới được tạo và một quản lý dự án được gán.
 */
@Getter
public class ManagerAssignedToProjectEvent extends ApplicationEvent {

    private final Integer projectId;
    private final String projectName;
    private final Integer managerId;
    private final String actorUsername;

    public ManagerAssignedToProjectEvent(Object source, Integer projectId, String projectName, Integer managerId, String actorUsername) {
        super(source);
        this.projectId = projectId;
        this.projectName = projectName;
        this.managerId = managerId;
        this.actorUsername = actorUsername;
    }
}