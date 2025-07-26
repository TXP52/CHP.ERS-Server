package com.chp.chpers.common.event.project;

import lombok.Getter;
import org.springframework.context.ApplicationEvent;

/**
 * Sự kiện được phát ra khi thông tin chung của một dự án được cập nhật.
 */
@Getter
public class ProjectInfoUpdatedEvent extends ApplicationEvent {

    private final Integer projectId;
    private final String actorUsername;

    public ProjectInfoUpdatedEvent(Object source, Integer projectId, String actorUsername) {
        super(source);
        this.projectId = projectId;
        this.actorUsername = actorUsername;
    }
}