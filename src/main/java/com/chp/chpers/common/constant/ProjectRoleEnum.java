package com.chp.chpers.common.constant;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum ProjectRoleEnum {
    PROJECT_DIRECTOR(0, "Giám đốc dự án"),
    DEPUTY_PROJECT_DIRECTOR(1, "Phó giám đốc dự án"),
    PROJECT_MANAGER(2, "Trưởng nhóm dự án"),
    DEPUTY_PROJECT_MANAGER(3, "PHó trưởng nhóm dự án"),
    EMPLOYEE(4, "Nhân viên dự án");

    private final Integer role;
    private final String description;
}
