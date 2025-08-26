package com.chp.chpers.common.event.user;

import lombok.Getter;
import org.springframework.context.ApplicationEvent;

@Getter
public class NewUserRegisteredEvent extends ApplicationEvent {
    private final Integer newUserId;
    private final String actorUsername;

    public NewUserRegisteredEvent(Object source, Integer newUserId, String actorUsername) {
        super(source);
        this.newUserId = newUserId;
        this.actorUsername = actorUsername;
    }
}