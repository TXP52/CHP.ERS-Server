package com.chp.chpers.common.constant;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@AllArgsConstructor
public enum StatusEnum {
    None(0),
    Extracted(1);

    private final Integer type;
}
