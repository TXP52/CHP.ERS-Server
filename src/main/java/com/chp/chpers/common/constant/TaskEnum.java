package com.chp.chpers.common.constant;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class TaskEnum {
    public enum Status {
        OPEN(0),
        IN_PROGRESS(1),
        DONE(2),
        CANCELLED(3);

        private final Integer code;

        Status(Integer code) {
            this.code = code;
        }
    }
    public enum RequestStatus {
        PENDING(0),
        APPROVED(1),
        REJECTED(2);

        private final Integer code;

        RequestStatus(Integer code) {
            this.code = code;
        }
    }
}
