package com.chp.chpers.common.exception;

import lombok.Getter;

/**
 * Một Exception đặc biệt được ném ra bởi ApprovalAspect khi một hành động bị
 * chặn lại để chờ phê duyệt.
 * Nó không đại diện cho một lỗi, mà là một luồng xử lý thành công thay thế.
 * Nó mang theo ID của yêu cầu phê duyệt đã được tạo.
 */
@Getter
public class ApprovalPendingException extends RuntimeException {

    private final Long approvalRequestId;

    public ApprovalPendingException(Long approvalRequestId) {
        super("Request submitted for approval with ID: " + approvalRequestId);
        this.approvalRequestId = approvalRequestId;
    }
}
