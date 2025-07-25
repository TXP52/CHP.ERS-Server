package com.chp.chpers.common.notification.resolver.department;

import com.chp.chpers.common.event.department.UserAssignedToDepartmentEvent;
import com.chp.chpers.common.notification.NotificationEventContextResolver;
import com.chp.chpers.entity.DepartmentEntity;
import com.chp.chpers.entity.UserEntity;
import com.chp.chpers.repository.DepartmentRepository;
import com.chp.chpers.repository.UserRepository;
import com.chp.chpers.util.NotificationContext;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEvent;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class UserAssignedToDepartmentEventResolver implements NotificationEventContextResolver<UserAssignedToDepartmentEvent> {

    private final UserRepository userRepo;
    private final DepartmentRepository deptRepo;
    private final ObjectMapper objectMapper;

    @Override
    public boolean supports(ApplicationEvent event) {
        return event instanceof UserAssignedToDepartmentEvent;
    }

    @Override
    public Optional<NotificationContext> resolve(UserAssignedToDepartmentEvent event) {
        Optional<UserEntity> targetUserOpt = userRepo.findById(event.getTargetUserId());
        Optional<UserEntity> actorOpt = userRepo.findOneByUsername(event.getActorUsername());
        Optional<DepartmentEntity> departmentOpt = deptRepo.findById(event.getDepartmentId());

        if (targetUserOpt.isEmpty() || actorOpt.isEmpty() || departmentOpt.isEmpty()) {
            return Optional.empty();
        }

        // --- Tạo navigationPayload ---
        ObjectNode payload = objectMapper.createObjectNode();
        ObjectNode params = objectMapper.createObjectNode();
        payload.put("action", "VIEW_DEPARTMENT_DETAIL");
        params.put("departmentId", departmentOpt.get().getId());
        payload.set("params", params);
        // --- Kết thúc tạo navigationPayload ---

        return Optional.of(NotificationContext.builder()
                .actor(actorOpt.get())
                .targetUser(targetUserOpt.get())
                .additionalData(Map.of("department", departmentOpt.get()))
                .navigationPayload(payload) // <-- Gán payload
                .build());
    }
}