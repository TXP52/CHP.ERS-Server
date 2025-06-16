package com.chp.chpers.service;

import com.chp.chpers.dto.CompanyDTO;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.web.multipart.MultipartFile;

public interface CompanyService {
    Integer createCompany(CompanyDTO.CreateCompanyRequest dto, MultipartFile logoFile);

    // Thêm tham số MultipartFile logoFile
    void updateCompany(Integer id, CompanyDTO.UpdateCompanyRequest dto, MultipartFile logoFile);

    void disableCompany(Integer id);
    CompanyDTO.CompanyDetail getCompanyDetail(Integer id);
    CompanyDTO.ListCompanyResponse listCompanies();
}
