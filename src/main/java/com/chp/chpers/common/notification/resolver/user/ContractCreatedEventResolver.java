package com.chp.chpers.common.notification.resolver.user;

import com.chp.chpers.common.event.user.ContractCreatedEvent;
import com.chp.chpers.common.notification.NotificationEventContextResolver;
import com.chp.chpers.entity.EmployeeContractEntity;
import com.chp.chpers.entity.UserEntity;
import com.chp.chpers.repository.EmployeeContractRepository;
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
public class ContractCreatedEventResolver implements NotificationEventContextResolver<ContractCreatedEvent> {

    private final UserRepository userRepo;
    private final EmployeeContractRepository contractRepo;
    private final ObjectMapper objectMapper;

    @Override
    public boolean supports(ApplicationEvent event) {
        return event instanceof ContractCreatedEvent;
    }

    @Override
    public Optional<NotificationContext> resolve(ContractCreatedEvent event) {
        Optional<EmployeeContractEntity> contractOpt = contractRepo.findById(event.getContractId());
        Optional<UserEntity> actorOpt = userRepo.findOneByUsername(event.getActorUsername());

        if (contractOpt.isEmpty() || actorOpt.isEmpty()) {
            return Optional.empty();
        }

        EmployeeContractEntity contract = contractOpt.get();
        UserEntity targetUser = contract.getUser(); // Người nhận thông báo là nhân viên có hợp đồng
        UserEntity actor = actorOpt.get();

        // --- Tạo navigationPayload ---
        ObjectNode payload = objectMapper.createObjectNode();
        ObjectNode params = objectMapper.createObjectNode();
        payload.put("action", "VIEW_CONTRACT_DETAIL");
        params.put("contractId", contract.getId());
        payload.set("params", params);
        // --- Kết thúc tạo navigationPayload ---

        return Optional.of(NotificationContext.builder()
                .actor(actor)
                .targetUser(targetUser)
                .additionalData(Map.of("contract", contract))
                .navigationPayload(payload)
                .build());
    }
}