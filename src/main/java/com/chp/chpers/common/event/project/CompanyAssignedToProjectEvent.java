// TẠO FILE MỚI: chp-cdc/chp-ers.server/CHP-CDC-CHP-ERS.Server-247c2deb06ad52226cef50be989619b3bf3b1415/src/main/java/com/chp/chpers/common/event/project/CompanyAssignedToProjectEvent.java
package com.chp.chpers.common.event.project;

import lombok.Getter;
import org.springframework.context.ApplicationEvent;

@Getter
public class CompanyAssignedToProjectEvent extends ApplicationEvent {
    private final Integer projectId;
    private final Integer companyId;
    private final String actorUsername;

    public CompanyAssignedToProjectEvent(Object source, Integer projectId, Integer companyId, String actorUsername) {
        super(source);
        this.projectId = projectId;
        this.companyId = companyId;
        this.actorUsername = actorUsername;
    }
}