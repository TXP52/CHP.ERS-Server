package com.chp.chpers.service;

import com.chp.chpers.dto.CompanyCategoryDTO;
import com.chp.chpers.model.PaginatedResponse;

import java.util.List;

public interface CompanyCategoryService {

    Integer createCompanyCategory(CompanyCategoryDTO.CreateCompanyCategoryRequest request);

    void updateCompanyCategory(Integer categoryId, CompanyCategoryDTO.UpdateCompanyCategoryRequest request);

    void deleteCompanyCategory(Integer categoryId);

    CompanyCategoryDTO.CompanyCategoryDetail getCompanyCategoryDetail(Integer categoryId);

    List<CompanyCategoryDTO.CompanyCategoryListItem> listAllCompanyCategories();

    PaginatedResponse<CompanyCategoryDTO.CompanyCategoryListItem> listCompanyCategories(
            String search, int page, int size, String sortBy, String sortDir
    );
}