package com.chp.chpers.service.impl;

import com.chp.chpers.dto.organization.OrganizationResponse;
import com.chp.chpers.entity.OrganizationEntity;
import com.chp.chpers.repository.OrganizationRepository;
import com.chp.chpers.service.OrganizationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class OrganizationServiceImpl implements OrganizationService {
    private final OrganizationRepository organizationRepository;

    @Override
    public List<OrganizationResponse> getOrganizationsByType(Integer type) {
        List<OrganizationEntity> organizations = organizationRepository.findByType(type);
        return organizations.stream()
                .map(org -> OrganizationResponse.builder()
                        .id(org.getId())
                        .name(org.getName())
                        .mobile(org.getMobile())
                        .type(org.getType())
                        .address(org.getAddress())
                        .build())
                .collect(Collectors.toList());
    }
} 