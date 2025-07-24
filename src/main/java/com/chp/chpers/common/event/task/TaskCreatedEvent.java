package com.chp.chpers.common.event.task;

import lombok.Getter;
import org.springframework.context.ApplicationEvent;

/**
 * Sự kiện được phát ra khi một task mới được tạo.
 */
@Getter
public class TaskCreatedEvent extends ApplicationEvent {

    private final Integer taskId;
    private final String taskTitle;
    private final Integer projectId;
    private final Integer assigneeId; // có thể null nếu chưa gán
    private final String creatorUsername;

    public TaskCreatedEvent(Object source, Integer taskId, String taskTitle, Integer projectId, Integer assigneeId, String creatorUsername) {
        super(source);
        this.taskId = taskId;
        this.taskTitle = taskTitle;
        this.projectId = projectId;
        this.assigneeId = assigneeId;
        this.creatorUsername = creatorUsername;
    }
}