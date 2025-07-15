package com.chp.chpers.common.event.category;


import lombok.Getter;
import org.springframework.context.ApplicationEvent;

@Getter
public class CompanyUpdatedEvent extends ApplicationEvent {
    private final Integer companyId;
    private final String oldName;
    private final String newName;

    public CompanyUpdatedEvent(Object source, Integer companyId, String oldName, String newName) {
        super(source);
        this.companyId = companyId;
        this.oldName = oldName;
        this.newName = newName;
    }
}
