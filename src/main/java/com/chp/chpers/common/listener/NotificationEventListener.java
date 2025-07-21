package com.chp.chpers.common.listener;

import com.chp.chpers.common.notification.NotificationEventContextResolver;
import com.chp.chpers.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEvent;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class NotificationEventListener {

    // Sử dụng wildcard '?' để khai báo đúng chuẩn generics
    private final List<NotificationEventContextResolver<?>> contextResolvers;
    private final NotificationService notificationService;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handleBusinessEvent(ApplicationEvent event) {
        String eventType = event.getClass().getSimpleName();
        log.info("Received event of type: {}. Finding a context resolver.", eventType);

        contextResolvers.stream()
                .filter(resolver -> resolver.supports(event))
                .findFirst()
                .ifPresentOrElse(
                        resolver -> {
                            log.debug("Found resolver: {}", resolver.getClass().getSimpleName());

                            // <<< PHẦN SỬA LỖI QUAN TRỌNG >>>
                            // Ép kiểu an toàn resolver về kiểu có thể xử lý ApplicationEvent
                            // Điều này an toàn vì chúng ta đã kiểm tra bằng resolver.supports(event)
                            @SuppressWarnings("unchecked")
                            NotificationEventContextResolver<ApplicationEvent> castedResolver = (NotificationEventContextResolver<ApplicationEvent>) resolver;

                            castedResolver.resolve(event).ifPresent(context -> {
                                // Bây giờ 'context' chắc chắn là NotificationContext
                                notificationService.processAndSend(context, eventType);
                            });
                        },
                        () -> log.warn("No NotificationEventContextResolver found for event type: {}", eventType)
                );
    }
}