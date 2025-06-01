package com.chp.chpers.service;

import com.chp.chpers.dto.CompanyDTO;
import com.fasterxml.jackson.databind.JsonNode;

public interface CompanyService {
    Integer createCompany(CompanyDTO.CreateRequest dto);
    void updateCompany(Integer id, CompanyDTO.UpdateRequest dto);  // thêm param id
    void disableCompany(Integer id);
    CompanyDTO.Detail getCompanyDetail(Integer id);
    CompanyDTO.ListResponse listCompanies();
}
