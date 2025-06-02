package com.chp.chpers.service;

import com.chp.chpers.dto.CompanyDTO;
import com.fasterxml.jackson.databind.JsonNode;

public interface CompanyService {
    Integer createCompany(CompanyDTO.CreateCompanyRequest dto);
    void updateCompany(Integer id, CompanyDTO.UpdateCompanyRequest dto);  // thêm param id
    void disableCompany(Integer id);
    CompanyDTO.CompanyDetail getCompanyDetail(Integer id);
    CompanyDTO.ListCompanyResponse listCompanies();
}
