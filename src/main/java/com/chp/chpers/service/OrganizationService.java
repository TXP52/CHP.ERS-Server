package com.chp.chpers.service;


import com.chp.chpers.dto.organization.OrganizationResponse;

import java.util.List;

public interface OrganizationService {
    List<OrganizationResponse> getOrganizationsByType(Integer type);
} 