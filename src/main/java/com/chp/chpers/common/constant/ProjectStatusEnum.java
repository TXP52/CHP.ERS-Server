package com.chp.chpers.common.constant;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;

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

    /**
     * Tìm Enum từ mã code.
     * @param code Mã code (0, 1, 2, ...).
     * @return ProjectStatusEnum tương ứng, hoặc null nếu không tìm thấy.
     */
    public static ProjectStatusEnum fromCode(Integer code) {
        if (code == null) {
            return null;
        }
        return Arrays.stream(values())
                .filter(e -> e.code.equals(code))
                .findFirst()
                .orElse(null);
    }
}