package com.chp.chpers.common.event.user;

import lombok.Getter;
import org.springframework.context.ApplicationEvent;

@Getter
public class CertificateExpiringEvent extends ApplicationEvent {
    private final Integer certificateId;
    private final long daysUntilExpiry;

    public CertificateExpiringEvent(Object source, Integer certificateId, long daysUntilExpiry) {
        super(source);
        this.certificateId = certificateId;
        this.daysUntilExpiry = daysUntilExpiry;
    }
}