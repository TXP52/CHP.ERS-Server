package com.chp.chpers.common.notification.resolver.company;

import com.chp.chpers.common.event.company.CompanyInfoUpdatedEvent;
import com.chp.chpers.common.notification.NotificationEventContextResolver;
import com.chp.chpers.entity.CompanyEntity;
import com.chp.chpers.entity.UserEntity;
import com.chp.chpers.repository.CompanyRepository;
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
public class CompanyInfoUpdatedEventResolver implements NotificationEventContextResolver<CompanyInfoUpdatedEvent> {

    private final UserRepository userRepo;
    private final CompanyRepository companyRepo;
    private final ObjectMapper objectMapper;

    @Override
    public boolean supports(ApplicationEvent event) {
        return event instanceof CompanyInfoUpdatedEvent;
    }

    @Override
    public Optional<NotificationContext> resolve(CompanyInfoUpdatedEvent event) {
        Optional<UserEntity> actorOpt = userRepo.findOneByUsername(event.getActorUsername());
        Optional<CompanyEntity> companyOpt = companyRepo.findById(event.getCompanyId());

        if (actorOpt.isEmpty() || companyOpt.isEmpty()) {
            return Optional.empty();
        }

        // --- Tạo navigationPayload ---
        ObjectNode payload = objectMapper.createObjectNode();
        ObjectNode params = objectMapper.createObjectNode();
        payload.put("action", "VIEW_COMPANY_DETAIL");
        params.put("companyId", companyOpt.get().getId());
        payload.set("params", params);
        // --- Kết thúc tạo navigationPayload ---

        return Optional.of(NotificationContext.builder()
                .actor(actorOpt.get())
                .additionalData(Map.of("company", companyOpt.get()))
                .navigationPayload(payload) // <-- Gán payload
                .build());
    }
}