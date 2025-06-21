package com.chp.chpers.common.constant;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;


public class TaskEnum {
    @Getter
    @AllArgsConstructor
    public enum Status {
        IN_PROGRESS (0, "Đang tiến hành"),
        COMPLETED(1,"Đã hoàn thành"),
        ON_HOLD(2,"Đang trì hoãn"),
        BEHIND_SCHEDULE(3, "Chậm tiến độ"),;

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
        PENDING(0, "Đang chờ phê duyệt"),
        APPROVED(1, "Đã phê duyệt"),
        REJECTED(2, "Đã từ chối"),;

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
