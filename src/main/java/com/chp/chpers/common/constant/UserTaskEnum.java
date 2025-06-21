package com.chp.chpers.common.constant;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum UserTaskEnum {
    APPROVER(0),
    ASSIGNEE(1),
    ASSIGNER(2),
    OBSERVER(3);
    private final Integer code;
}
