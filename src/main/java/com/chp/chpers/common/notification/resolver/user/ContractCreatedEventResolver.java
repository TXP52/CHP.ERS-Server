package com.chp.chpers.common.notification.resolver.user;

import com.chp.chpers.common.event.user.ContractCreatedEvent;
import com.chp.chpers.common.notification.NotificationEventContextResolver;
import com.chp.chpers.entity.EmployeeContractEntity;
import com.chp.chpers.entity.UserEntity;
import com.chp.chpers.repository.EmployeeContractRepository;
import com.chp.chpers.repository.UserRepository;
import com.chp.chpers.util.NotificationContext;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEvent;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class ContractCreatedEventResolver implements NotificationEventContextResolver<ContractCreatedEvent> {

    private final EmployeeContractRepository contractRepo;
    private final UserRepository userRepo;

    @Override
    public boolean supports(ApplicationEvent event) {
        return event instanceof ContractCreatedEvent;
    }

    @Override
    public Optional<NotificationContext> resolve(ContractCreatedEvent event) {
        return contractRepo.findById(event.getContractId()).map(contract -> {
            UserEntity actor = userRepo.findOneByUsername(event.getActorUsername()).orElse(null);
            UserEntity targetUser = contract.getUser();

            if (actor == null || targetUser == null) {
                return null;
            }

            return NotificationContext.builder()
                    .actor(actor)
                    .targetUser(targetUser)
                    .additionalData(Map.of("contract", contract))
                    .build();
        });
    }
}