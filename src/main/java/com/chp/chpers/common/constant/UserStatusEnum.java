package com.chp.chpers.common.constant;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum UserStatusEnum {
    INACTIVE(0 ),
    ACTIVE(1),
    SUSPENDED(2);

    private final Integer code;

}
