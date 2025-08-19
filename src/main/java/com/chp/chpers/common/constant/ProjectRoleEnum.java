package com.chp.chpers.common.constant;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;

@Getter
@AllArgsConstructor
public enum ProjectRoleEnum {
    PROJECT_DIRECTOR(0, "Giám đốc dự án"),
    TEAM_LEAD(1, "Trưởng nhóm"),
    MEMBER(2, "Thành viên");

    private final Integer code;
    private final String roleName;

    /**
     * Tìm hằng số Enum từ mã code.
     * @param code Mã code (0, 1, 2).
     * @return ProjectRoleEnum tương ứng, hoặc null nếu không tìm thấy.
     */
    public static ProjectRoleEnum fromCode(Integer code) {
        if (code == null) {
            return null;
        }
        return Arrays.stream(values())
                .filter(e -> e.code.equals(code))
                .findFirst()
                .orElse(null);
    }
}