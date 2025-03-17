package com.chp.chpers.common.constant;

import lombok.AllArgsConstructor;
import lombok.Getter;
@Getter
@AllArgsConstructor
public enum RegistrationStatus {
    TIME_CONSTRAINT(0),
    ALREADY_REGISTERED(1),
    NOT_VERIFIED(2),
    SUCCESS(3);

    private final Integer type;
}