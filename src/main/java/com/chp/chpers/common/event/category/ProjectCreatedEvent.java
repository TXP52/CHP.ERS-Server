package com.chp.chpers.common.event.category;


import lombok.Getter;
import org.springframework.context.ApplicationEvent;

@Getter
public class ProjectCreatedEvent extends ApplicationEvent {
    private final Integer projectId;
    private final String projectName;
    private final String projectType;

    public ProjectCreatedEvent(Object source, Integer projectId, String projectName, String projectType) {
        super(source);
        this.projectId = projectId;
        this.projectName = projectName;
        this.projectType = projectType;
    }
}
