package com.chp.chpers.common.event.approval;

import com.chp.chpers.entity.ApprovalRequestEntity;
import lombok.Getter;
import org.springframework.context.ApplicationEvent;

@Getter
public class ApprovalRejectedEvent extends ApplicationEvent {

    private final ApprovalRequestEntity request;

    public ApprovalRejectedEvent(Object source, ApprovalRequestEntity request) {
        super(source);
        this.request = request;
    }
}