package com.chp.chpers.common.event.notification;

import lombok.Getter;
import org.springframework.context.ApplicationEvent;

/**
 * Sự kiện được phát ra ngay sau khi một yêu cầu phê duyệt mới được tạo và lưu.
 * CHỈ mang theo ID của yêu cầu để tránh lỗi detached entity trong các listener bất đồng bộ.
 */
@Getter
public class ApprovalRequestCreatedEvent extends ApplicationEvent {

    private final Long requestId;

    public ApprovalRequestCreatedEvent(Object source, Long requestId) { // <<< THAY ĐỔI: Constructor
        super(source);
        this.requestId = requestId;
    }
}