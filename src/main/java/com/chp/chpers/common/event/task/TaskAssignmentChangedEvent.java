package com.chp.chpers.common.event.task;

import lombok.Getter;
import org.springframework.context.ApplicationEvent;

/**
 * Sự kiện được phát ra khi có sự thay đổi về assignment trong task (gán hoặc gỡ user).
 */
@Getter
public class TaskAssignmentChangedEvent extends ApplicationEvent {

    public enum ChangeType {
        ASSIGNED, REMOVED
    }

    private final Integer taskId;
    private final Integer targetUserId;
    private final String role; // vai trò của user trong task
    private final String actorUsername;
    private final ChangeType changeType;
    private final Integer projectId; // để dễ navigation

    public TaskAssignmentChangedEvent(Object source, Integer taskId, Integer targetUserId, String role, String actorUsername, ChangeType changeType, Integer projectId) {
        super(source);
        this.taskId = taskId;
        this.targetUserId = targetUserId;
        this.role = role;
        this.actorUsername = actorUsername;
        this.changeType = changeType;
        this.projectId = projectId;
    }
}