package com.chp.chpers.common.event.department;

import lombok.Getter;
import org.springframework.context.ApplicationEvent;

/**
 * Sự kiện được phát ra sau khi một phòng ban mới được tạo thành công.
 */
@Getter
public class DepartmentCreatedEvent extends ApplicationEvent {

    private final Integer departmentId;
    private final String departmentName;
    private final Integer departmentHeadId;
    private final String actorUsername;

    public DepartmentCreatedEvent(Object source, Integer departmentId, String departmentName, Integer departmentHeadId, String actorUsername) {
        super(source);
        this.departmentId = departmentId;
        this.departmentName = departmentName;
        this.departmentHeadId = departmentHeadId;
        this.actorUsername = actorUsername;
    }
}