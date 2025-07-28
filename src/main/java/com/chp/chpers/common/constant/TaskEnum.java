package com.chp.chpers.common.constant;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;


public class TaskEnum {
    @Getter
    @AllArgsConstructor
    public enum Status {
        ASSIGNED(0, "Đã giao"),
        IN_PROGRESS(1, "Đang tiến hành"),
        COMPLETED(2, "Đã hoàn thành"),
        ON_HOLD(3, "Đang trì hoãn"),
        BEHIND_SCHEDULE(4, "Chậm tiến độ"),
        ;

        private final Integer code;
        private final String description;

        public static String getDescriptionByCode(Integer code) {
            return Arrays.stream(values())
                    .filter(e -> e.code.equals(code))
                    .map(Status::getDescription)
                    .findFirst()
                    .orElse("Không xác định");
        }
    }

    @Getter
    @AllArgsConstructor
    public enum RequestStatus {

        PENDING(0, "Đang chờ duyệt"),
        APPROVED(1, "Đã phê duyệt"),
        REJECTED(2, "Đã từ chối"),
        CANCELED(3, "Đã hủy"),
        NEEDS_REVISION(4, "Cần chỉnh sửa");

        private final Integer code;
        private final String description;

        public static String getDescriptionByCode(Integer code) {
            return Arrays.stream(values())
                    .filter(e -> e.code.equals(code))
                    .map(RequestStatus::getDescription)
                    .findFirst()
                    .orElse("Không xác định");
        }

    }

}
