
package com.chp.chpers.common.event.task;

import lombok.Getter;
import org.springframework.context.ApplicationEvent;

/**
 * Sự kiện được phát ra khi một task bị xóa (soft delete).
 */
@Getter
public class TaskDeletedEvent extends ApplicationEvent {

    private final Integer taskId;
    private final String taskTitle;
    private final Integer projectId;
    private final String actorUsername;

    public TaskDeletedEvent(Object source, Integer taskId, String taskTitle, Integer projectId, String actorUsername) {
        super(source);
        this.taskId = taskId;
        this.taskTitle = taskTitle;
        this.projectId = projectId;
        this.actorUsername = actorUsername;
    }
}