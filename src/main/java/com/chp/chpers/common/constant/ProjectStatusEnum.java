package com.chp.chpers.common.constant;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum ProjectStatusEnum {
    ASSIGNED(0, "Chưa bắt đầu"),
    IN_PROGRESS(1, "Đang tiến hành"),
    COMPLETED(2, "Đã hoàn thành"),
    ON_HOLD(3, "Đang trì hoãn"),
    BEHIND_SCHEDULE(4, "Chậm tiến độ");

    private final Integer code;
    private final String description;
}