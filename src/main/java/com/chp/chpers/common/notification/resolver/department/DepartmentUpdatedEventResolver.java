// File: src/main/java/com/chp/chpers/common/notification/resolver/DepartmentUpdatedEventResolver.java
package com.chp.chpers.common.notification.resolver;

import com.chp.chpers.common.event.department.DepartmentUpdatedEvent;
import com.chp.chpers.common.notification.NotificationEventContextResolver;
import com.chp.chpers.entity.DepartmentEntity;
import com.chp.chpers.entity.UserEntity;
import com.chp.chpers.repository.DepartmentRepository;
import com.chp.chpers.repository.UserRepository;
import com.chp.chpers.util.NotificationContext;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEvent;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class DepartmentUpdatedEventResolver implements NotificationEventContextResolver<DepartmentUpdatedEvent> {

    private final UserRepository userRepo;
    private final DepartmentRepository deptRepo;

    @Override
    public boolean supports(ApplicationEvent event) {
        return event instanceof DepartmentUpdatedEvent;
    }

    @Override
    public Optional<NotificationContext> resolve(DepartmentUpdatedEvent event) {
        Optional<UserEntity> actorOpt = userRepo.findOneByUsername(event.getActorUsername());
        Optional<DepartmentEntity> departmentOpt = deptRepo.findById(event.getDepartmentId());

        if (actorOpt.isEmpty() || departmentOpt.isEmpty()) {
            return Optional.empty();
        }

        // ĐÃ SỬA LỖI: Không gọi .recipients() nữa.
        // Chỉ cần cung cấp actor và phòng ban là đủ ngữ cảnh.
        return Optional.of(NotificationContext.builder()
                .actor(actorOpt.get())
                .additionalData(Map.of("department", departmentOpt.get()))
                .build());
    }
}