package com.chp.chpers.common.event.approval;

import com.chp.chpers.entity.ApprovalRequestEntity;
import lombok.Getter;
import org.springframework.context.ApplicationEvent;

/**
 * Sự kiện được phát ra khi một yêu cầu phê duyệt bị người gửi hủy.
 */
@Getter
public class ApprovalCancelledEvent extends ApplicationEvent {

    private final ApprovalRequestEntity request;

    public ApprovalCancelledEvent(Object source, ApprovalRequestEntity request) {
        super(source);
        this.request = request;
    }
}