package com.chp.chpers.common.constant;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum ApprovalStatusEnum {
    PENDING(0, "Đang chờ duyệt"),
    APPROVED(1, "Đã phê duyệt"),
    REJECTED(2, "Đã từ chối"),
    CANCELED(3, "Đã hủy"),
    NEEDS_REVISION(4, "Cần chỉnh sửa");

    private final int code;
    private final String description;
}