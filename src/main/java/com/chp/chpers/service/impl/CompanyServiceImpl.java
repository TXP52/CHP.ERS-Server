package com.chp.chpers.service.impl;

import com.chp.chpers.common.constant.ErrorEnum;
import com.chp.chpers.common.exception.APIException;
import com.chp.chpers.dto.CompanyDTO;
import com.chp.chpers.entity.CompanyEntity;
import com.chp.chpers.entity.UserEntity;
import com.chp.chpers.repository.CompanyEntityRepository;
import com.chp.chpers.repository.UserEntityRepository;
import com.chp.chpers.service.CompanyService;
import com.chp.chpers.util.CommonUtils;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CompanyServiceImpl implements CompanyService {

    private final CompanyEntityRepository companyRepo;
    private final UserEntityRepository userRepo;

    @Transactional
    @Override
    public Integer createCompany(CompanyDTO.CreateRequest dto) {
        UserEntity director = userRepo.findById(dto.directorId())
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND,
                        "Không tìm thấy directorId: " + dto.directorId()));

        CompanyEntity company = new CompanyEntity();
        copyCreateFields(dto, company);
        company.setDirector(director);
        company.setCreatedAt(LocalDateTime.now());
        company.setCreatedBy(CommonUtils.getCurrentUserName());
        company.setIsDeleted(false);
        company.setHistory(CommonUtils.MAPPER.createArrayNode());

        companyRepo.save(company);
        return company.getId();
    }

    @Transactional
    @Override
    public void updateCompany(Integer id, CompanyDTO.UpdateRequest dto) {
        CompanyEntity company = companyRepo.findByIdAndIsDeletedFalse(id);
        if (company == null) {
            throw new APIException(ErrorEnum.RESOURCE_NOT_FOUND,
                    "Không tìm thấy công ty với id: " + id);
        }

        UserEntity director = userRepo.findById(dto.directorId())
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND,
                        "Không tìm thấy directorId: " + dto.directorId()));

        // 1. Snapshot cũ
        ObjectNode snap = CommonUtils.toCompanySnapshot(company);
        ArrayNode newHistory = CommonUtils.appendHistory(company.getHistory(), snap);
        company.setHistory(newHistory);

        // 2. Cập nhật
        copyUpdateFields(dto, company);
        company.setDirector(director);
        company.setUpdatedAt(LocalDateTime.now());
        company.setUpdatedBy(CommonUtils.getCurrentUserName());

        companyRepo.save(company);
    }

    @Transactional
    @Override
    public void disableCompany(Integer id) {
        CompanyEntity company = companyRepo.findByIdAndIsDeletedFalse(id);
        if (company == null) {
            throw new APIException(ErrorEnum.RESOURCE_NOT_FOUND,
                    "Không tìm thấy công ty với id: " + id);
        }
        company.setIsDeleted(true);
        company.setUpdatedAt(LocalDateTime.now());
        company.setUpdatedBy(CommonUtils.getCurrentUserName());
        companyRepo.save(company);
    }

    @Override
    public CompanyDTO.Detail getCompanyDetail(Integer id) {
        CompanyEntity c = companyRepo.findByIdAndIsDeletedFalse(id);
        if (c == null) {
            throw new APIException(ErrorEnum.RESOURCE_NOT_FOUND,
                    "Không tìm thấy công ty với id: " + id);
        }
        String directorFullName = "";
        if (c.getDirector() != null && c.getDirector().getUserInfo() != null) {
            directorFullName = c.getDirector().getUserInfo().getFirstName()
                    + " " + c.getDirector().getUserInfo().getLastName();
        }
        return new CompanyDTO.Detail(
                c.getId(),
                c.getDirector() != null ? c.getDirector().getId() : null,
                directorFullName,
                c.getName(),
                c.getTaxCode(),
                c.getAddress(),
                c.getPhone(),
                c.getEmail(),
                c.getLogo(),
                c.getRepresentativeName(),
                c.getEstablishedDate(),
                c.getIndustry(),
                c.getWebsite()
        );
    }

    @Override
    public CompanyDTO.ListResponse listCompanies() {
        var list = companyRepo.findByIsDeletedFalse().stream()
                .map(c -> new CompanyDTO.ListItem(
                        c.getId(),
                        c.getName(),
                        c.getTaxCode(),
                        c.getIndustry()
                ))
                .collect(Collectors.toList());
        return new CompanyDTO.ListResponse(list);
    }


    /*--------- Helper copy fields ----------*/
    private static void copyCreateFields(CompanyDTO.CreateRequest src, CompanyEntity dst) {
        dst.setName(src.name());
        dst.setTaxCode(src.taxCode());
        dst.setAddress(src.address());
        dst.setPhone(src.phone());
        dst.setEmail(src.email());
        dst.setLogo(src.logo());
        dst.setRepresentativeName(src.representativeName());
        dst.setEstablishedDate(src.establishedDate());
        dst.setIndustry(src.industry());
        dst.setWebsite(src.website());
    }

    private static void copyUpdateFields(CompanyDTO.UpdateRequest src, CompanyEntity dst) {
        dst.setName(src.name());
        dst.setTaxCode(src.taxCode());
        dst.setAddress(src.address());
        dst.setPhone(src.phone());
        dst.setEmail(src.email());
        dst.setLogo(src.logo());
        dst.setRepresentativeName(src.representativeName());
        dst.setEstablishedDate(src.establishedDate());
        dst.setIndustry(src.industry());
        dst.setWebsite(src.website());
    }
}
