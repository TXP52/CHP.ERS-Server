package com.chp.chpers.common.listener;
import com.chp.chpers.common.event.cache.UserContextChangedEvent;
import com.chp.chpers.config.cache.UserContextCacheService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class UserContextChangeListener {
    private final UserContextCacheService cacheService;

    @Async // Chạy bất đồng bộ để không block luồng chính
    @EventListener
    public void handleContextChange(UserContextChangedEvent event) {
        cacheService.reloadUserContext(event.getUserId());
    }
}