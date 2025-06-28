package com.chp.chpers.common.event.approval;

import com.chp.chpers.entity.ApprovalRequestEntity;
import lombok.Getter;
import org.springframework.context.ApplicationEvent;

/**
 * Sự kiện được phát ra sau khi một yêu cầu (ApprovalRequest) được phê duyệt thành công.
 * Nó mang theo toàn bộ entity của yêu cầu để các listener có thể xử lý nghiệp vụ tương ứng.
 */
@Getter
public class ApprovalExecutedEvent extends ApplicationEvent {

    private final ApprovalRequestEntity request;

    public ApprovalExecutedEvent(Object source, ApprovalRequestEntity request) {
        super(source);
        this.request = request;
    }
}