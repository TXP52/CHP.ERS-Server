package com.chp.chpers.common.event.company;

import lombok.Getter;
import org.springframework.context.ApplicationEvent;

@Getter
public class CompanyInfoUpdatedEvent extends ApplicationEvent {
    private final Integer companyId;
    private final String actorUsername;

    public CompanyInfoUpdatedEvent(Object source, Integer companyId, String actorUsername) {
        super(source);
        this.companyId = companyId;
        this.actorUsername = actorUsername;
    }
}