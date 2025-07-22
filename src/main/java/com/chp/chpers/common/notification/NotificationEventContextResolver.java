package com.chp.chpers.common.notification;

import com.chp.chpers.util.NotificationContext;
import org.springframework.context.ApplicationEvent;
import java.util.Optional;

/**
 * Interface cho các "chiến lược" phân giải một ApplicationEvent
 * thành một NotificationContext cần thiết để gửi thông báo.
 * @param <E> Kiểu sự kiện cụ thể mà resolver này hỗ trợ.
 */
public interface NotificationEventContextResolver<E extends ApplicationEvent> {
    boolean supports(ApplicationEvent event);
    Optional<NotificationContext> resolve(E event);
}