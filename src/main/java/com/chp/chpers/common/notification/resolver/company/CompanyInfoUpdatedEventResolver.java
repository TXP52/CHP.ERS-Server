package com.chp.chpers.common.notification.resolver.company;

import com.chp.chpers.common.event.company.CompanyInfoUpdatedEvent;
import com.chp.chpers.common.notification.NotificationEventContextResolver;
import com.chp.chpers.entity.CompanyEntity;
import com.chp.chpers.entity.UserEntity;
import com.chp.chpers.repository.CompanyRepository;
import com.chp.chpers.repository.EmployeeContractRepository;
import com.chp.chpers.repository.UserRepository;
import com.chp.chpers.util.NotificationContext;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEvent;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class CompanyInfoUpdatedEventResolver implements NotificationEventContextResolver<CompanyInfoUpdatedEvent> {

    private final UserRepository userRepo;
    private final CompanyRepository companyRepo;
    private final EmployeeContractRepository contractRepo;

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

        return Optional.of(NotificationContext.builder()
                .actor(actorOpt.get())
                .additionalData(Map.of("company", companyOpt.get()))
                .build());
    }
}