package com.chp.chpers.common.event.user;

import lombok.Getter;
import org.springframework.context.ApplicationEvent;

@Getter
public class ContractCreatedEvent extends ApplicationEvent {
    private final Integer contractId;
    private final String actorUsername;

    public ContractCreatedEvent(Object source, Integer contractId, String actorUsername) {
        super(source);
        this.contractId = contractId;
        this.actorUsername = actorUsername;
    }
}