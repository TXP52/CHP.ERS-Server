package com.chp.chpers.common.constant;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum ProjectRoleEnum {
    //Giám đốc dự án, Phó giám đốc dự án, Trưởng dự án, Phó dự án đều có thể sửa được thông tin dự án, gán nhân viên vào dự án
    //Nhân viên dự án chỉ có thể xem thông tin dự án, xem danh sách nhân viên trong dự án, xem danh sách công việc trong dự án, xem được yêu cầu đã gửi của bản thân

    PROJECT_DIRECTOR(0, "Giám đốc dự án"),
    DEPUTY_PROJECT_DIRECTOR(1, "Phó giám đốc dự án"),
    PROJECT_MANAGER(2, "Trưởng dự án"),
    DEPUTY_PROJECT_MANAGER(3, "Phó dự án"),
    EMPLOYEE(4, "Nhân viên dự án");

    private final Integer code;
    private final String roleName;
}
