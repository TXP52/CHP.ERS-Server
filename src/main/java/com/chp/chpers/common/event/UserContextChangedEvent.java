package com.chp.chpers.common.event;
import lombok.Getter;
import org.springframework.context.ApplicationEvent;

@Getter
public class UserContextChangedEvent extends ApplicationEvent {
    private final Integer userId;
    public UserContextChangedEvent(Object source, Integer userId) {
        super(source);
        this.userId = userId;
    }
}