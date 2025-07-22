package com.chp.chpers.common.event.user;

import lombok.Getter;
import org.springframework.context.ApplicationEvent;

@Getter
public class ContractExpiringEvent extends ApplicationEvent {
    private final Integer contractId;
    private final long daysUntilExpiry;

    public ContractExpiringEvent(Object source, Integer contractId, long daysUntilExpiry) {
        super(source);
        this.contractId = contractId;
        this.daysUntilExpiry = daysUntilExpiry;
    }
}