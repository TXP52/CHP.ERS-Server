// File: src/main/java/com/chp/chpers/event/CompanyCreatedEvent.java
package com.chp.chpers.common.event.notification;

import lombok.Getter;
import org.springframework.context.ApplicationEvent;

/**
 * Sự kiện được bắn ra khi một công ty mới được tạo thành công.
 */
@Getter
public class CompanyCreatedEvent extends ApplicationEvent {
    private final Integer companyId;
    private final String companyName;
    private final String actorUsername;

    public CompanyCreatedEvent(Object source, Integer companyId, String companyName, String actorUsername) {
        super(source);
        this.companyId = companyId;
        this.companyName = companyName;
        this.actorUsername = actorUsername;
    }
}
