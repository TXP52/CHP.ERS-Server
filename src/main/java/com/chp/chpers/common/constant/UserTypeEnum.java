package com.chp.chpers.common.constant;

import lombok.AllArgsConstructor;
import lombok.Getter;

@AllArgsConstructor
@Getter
public enum UserTypeEnum {
    ADMIN(1),
    USER(2);
    private final Integer type;
}
