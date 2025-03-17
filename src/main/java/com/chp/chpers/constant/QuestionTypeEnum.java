package com.chp.chpers.constant;

import lombok.AllArgsConstructor;
import lombok.Getter;

@AllArgsConstructor
@Getter
public enum QuestionTypeEnum {
    SINGLE_CHOICE(0),
    MULTIPLE_CHOICE(1);

    private final Integer type;
}