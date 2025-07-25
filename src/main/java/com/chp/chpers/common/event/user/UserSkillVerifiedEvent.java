package com.chp.chpers.common.event.user;

import lombok.Getter;
import org.springframework.context.ApplicationEvent;

@Getter
public class UserSkillVerifiedEvent extends ApplicationEvent {
    private final Integer userSkillId;
    private final String actorUsername;

    public UserSkillVerifiedEvent(Object source, Integer userSkillId, String actorUsername) {
        super(source);
        this.userSkillId = userSkillId;
        this.actorUsername = actorUsername;
    }
}