package com.chp.chpers.common.listener;

import com.chp.chpers.common.event.RolePermissionsChangedEvent;
import com.chp.chpers.config.cache.PermissionCacheService;
import com.chp.chpers.entity.RoleEntity;
import com.chp.chpers.entity.UserEntity;
import com.chp.chpers.repository.RoleRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;

@Component
@RequiredArgsConstructor
@Slf4j
public class PermissionCacheInvalidationListener {

    private final RoleRepository roleRepository;
    private final PermissionCacheService permissionCacheService;

    @Async // Chạy bất đồng bộ để không làm block luồng chính
    @EventListener
    @Transactional(readOnly = true) // Cần giao dịch để lazy-load danh sách user từ role
    public void handleRolePermissionsChanged(RolePermissionsChangedEvent event) {
        Integer roleId = event.getRoleId();
        log.info("Received RolePermissionsChangedEvent for roleId: {}. Invalidating user permission caches...", roleId);

        // Sử dụng Optional để xử lý trường hợp role không tìm thấy một cách an toàn
        roleRepository.findById(roleId).ifPresent(role -> {
            Set<UserEntity> affectedUsers = role.getUsers();
            if (affectedUsers == null || affectedUsers.isEmpty()) {
                log.info("Role ID: {} has no associated users. No cache to invalidate.", roleId);
                return;
            }

            log.info("Found {} users in role '{}' to invalidate cache for.", affectedUsers.size(), role.getName());

            affectedUsers.forEach(user -> {
                log.debug("Invalidating permission cache for userId: {}", user.getId());
                permissionCacheService.clearPermissionsForUser(user.getId());
            });

            log.info("Successfully invalidated permission caches for {} users of role '{}'.", affectedUsers.size(), role.getName());
        });
    }
}