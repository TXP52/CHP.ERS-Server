package com.chp.chpers.common.event.task;

import lombok.Getter;
import org.springframework.context.ApplicationEvent;

import java.util.List;

/**
 * Sự kiện được phát ra khi thông tin của task được cập nhật.
 */
@Getter
public class TaskInfoUpdatedEvent extends ApplicationEvent {

    private final Integer taskId;
    private final List<String> updatedFields; // danh sách field được update
    private final String actorUsername;
    private final Integer projectId;

    public TaskInfoUpdatedEvent(Object source, Integer taskId, List<String> updatedFields,
                                String actorUsername, Integer projectId) {
        super(source);
        this.taskId = taskId;
        this.updatedFields = updatedFields;
        this.actorUsername = actorUsername;
        this.projectId = projectId;
    }
}