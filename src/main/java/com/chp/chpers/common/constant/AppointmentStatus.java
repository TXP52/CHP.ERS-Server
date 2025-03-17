package com.chp.chpers.common.constant;

import lombok.AllArgsConstructor;
import lombok.Getter;

@AllArgsConstructor
@Getter
public enum AppointmentStatus {
    BOOKING(0),
    DONE(1),
    CANCELLED(3),
    FAILED(4);
    private final Integer type;
    //method to convert int to enum
    public static AppointmentStatus of(Integer s) {
        for (AppointmentStatus status : AppointmentStatus.values()) {
            if (status.type.equals(s)) {
                return status;
            }
        }
        return null;
    }
}
