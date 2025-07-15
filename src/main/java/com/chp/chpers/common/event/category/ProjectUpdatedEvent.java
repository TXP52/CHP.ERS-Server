package com.chp.chpers.common.event.category;

import lombok.Getter;
import org.springframework.context.ApplicationEvent;

@Getter
public class ProjectUpdatedEvent extends ApplicationEvent {
    private final Integer projectId;
    private final String oldName;
    private final String newName;
    private final String newType;
    private final Integer newConstructionLevel;

    public ProjectUpdatedEvent(Object source, Integer projectId, String oldName, String newName, String newType, Integer newConstructionLevel) {
        super(source);
        this.projectId = projectId;
        this.oldName = oldName;
        this.newName = newName;
        this.newType = newType;
        this.newConstructionLevel = newConstructionLevel;
    }
}