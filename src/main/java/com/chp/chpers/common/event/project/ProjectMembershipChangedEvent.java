package com.chp.chpers.common.event.project;

import lombok.Getter;
import org.springframework.context.ApplicationEvent;

/**
 * Sự kiện được phát ra khi có sự thay đổi về thành viên trong dự án (thêm, xóa, sửa vai trò).
 */
@Getter
public class ProjectMembershipChangedEvent extends ApplicationEvent {

    public enum ChangeType {
        ADDED, REMOVED, ROLE_UPDATED
    }

    private final Integer projectId;
    private final Integer targetUserId;
    private final String newRole; // Chỉ dùng cho ADDED và ROLE_UPDATED
    private final String actorUsername;
    private final ChangeType changeType;

    public ProjectMembershipChangedEvent(Object source, Integer projectId, Integer targetUserId, String newRole, String actorUsername, ChangeType changeType) {
        super(source);
        this.projectId = projectId;
        this.targetUserId = targetUserId;
        this.newRole = newRole;
        this.actorUsername = actorUsername;
        this.changeType = changeType;
    }
}