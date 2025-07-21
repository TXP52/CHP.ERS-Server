package com.chp.chpers.common.notification.resolver.department;

import com.chp.chpers.common.event.department.DepartmentCreatedEvent;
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
public class DepartmentCreatedEventResolver implements NotificationEventContextResolver<DepartmentCreatedEvent> {

    private final UserRepository userRepo;
    private final DepartmentRepository deptRepo;

    @Override
    public boolean supports(ApplicationEvent event) {
        return event instanceof DepartmentCreatedEvent;
    }

    @Override
    public Optional<NotificationContext> resolve(DepartmentCreatedEvent event) {
        // Lấy thông tin từ các ID trong event
        UserEntity actor = userRepo.findOneByUsername(event.getActorUsername()).orElse(null);
        UserEntity departmentHead = userRepo.findById(event.getDepartmentHeadId()).orElse(null);
        DepartmentEntity department = deptRepo.findById(event.getDepartmentId()).orElse(null);

        if (actor == null || departmentHead == null || department == null) {
            return Optional.empty();
        }

        return Optional.of(NotificationContext.builder()
                .actor(actor)
                .targetUser(departmentHead)
                .additionalData(Map.of("department", department))
                .build());
    }
}