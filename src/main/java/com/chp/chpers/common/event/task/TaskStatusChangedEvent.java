package com.chp.chpers.common.event.task;

import lombok.Getter;
import org.springframework.context.ApplicationEvent;

/**
 * Sự kiện được phát ra khi trạng thái của task được thay đổi.
 */
@Getter
public class TaskStatusChangedEvent extends ApplicationEvent {

    private final Integer taskId;
    private final String oldStatus;
    private final String newStatus;
    //    private final Integer completionPercentage;
    private final String changedByUsername;
    private final Integer projectId;

    public TaskStatusChangedEvent(Object source, Integer taskId, String oldStatus, String newStatus,
//                                  Integer completionPercentage,
                                  String changedByUsername, Integer projectId) {
        super(source);
        this.taskId = taskId;
        this.oldStatus = oldStatus;
        this.newStatus = newStatus;
//        this.completionPercentage = completionPercentage;
        this.changedByUsername = changedByUsername;
        this.projectId = projectId;
    }
}