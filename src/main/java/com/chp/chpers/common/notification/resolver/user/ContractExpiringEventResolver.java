package com.chp.chpers.common.notification.resolver.user;

import com.chp.chpers.common.event.user.ContractExpiringEvent;
import com.chp.chpers.common.notification.NotificationEventContextResolver;
import com.chp.chpers.entity.EmployeeContractEntity;
import com.chp.chpers.entity.UserEntity;
import com.chp.chpers.repository.EmployeeContractRepository;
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
public class ContractExpiringEventResolver implements NotificationEventContextResolver<ContractExpiringEvent> {

    private final EmployeeContractRepository contractRepo;
    private final ObjectMapper objectMapper; // Thêm dependency

    @Override
    public boolean supports(ApplicationEvent event) {
        return event instanceof ContractExpiringEvent;
    }

    @Override
    public Optional<NotificationContext> resolve(ContractExpiringEvent event) {
        return contractRepo.findById(event.getContractId()).map(contract -> {
            UserEntity targetUser = contract.getUser();
            if (targetUser == null) {
                return null;
            }

            // --- Tạo navigationPayload ---
            ObjectNode payload = objectMapper.createObjectNode();
            ObjectNode params = objectMapper.createObjectNode();
            payload.put("action", "VIEW_CONTRACT_DETAIL");
            params.put("contractId", contract.getId());
            payload.set("params", params);
            // --- Kết thúc tạo navigationPayload ---

            return NotificationContext.builder()
                    .targetUser(targetUser)
                    .additionalData(Map.of(
                            "contract", contract,
                            "daysUntilExpiry", event.getDaysUntilExpiry()
                    ))
                    .navigationPayload(payload) // <-- Gán payload
                    .build();
        });
    }
}