package com.chp.chpers.service.impl;

import com.chp.chpers.common.constant.ErrorEnum;
import com.chp.chpers.common.exception.APIException;
import com.chp.chpers.dto.CompanyDTO;
import com.chp.chpers.dto.UsersDTO;
import com.chp.chpers.entity.CompanyEntity;
import com.chp.chpers.entity.UserEntity;
import com.chp.chpers.repository.CompanyRepository;
import com.chp.chpers.repository.UserRepository;
import com.chp.chpers.service.AsyncFileService;
import com.chp.chpers.service.CompanyService;
import com.chp.chpers.util.CommonUtils;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.function.BiConsumer;
import java.util.stream.Collectors;

@Service
public class CompanyServiceImpl implements CompanyService {

    private final CompanyRepository companyRepo;
    private final UserRepository userRepo;
    private final AsyncFileService asyncFileService;

    // Callback function để cập nhật URL logo cho CompanyEntity
    private final BiConsumer<Integer, String> companyLogoUpdater;

    // Constructor để inject dependencies và khởi tạo callback
    public CompanyServiceImpl(CompanyRepository companyRepo, UserRepository userRepo, AsyncFileService asyncFileService) {
        this.companyRepo = companyRepo;
        this.userRepo = userRepo;
        this.asyncFileService = asyncFileService;

        // Khởi tạo hành động cập nhật logo
        this.companyLogoUpdater = (companyId, logoUrl) -> {
            this.companyRepo.findById(companyId).ifPresent(company -> {
                company.setLogo(logoUrl);
                this.companyRepo.save(company);
            });
        };
    }


    @Transactional
    @Override
    public Integer createCompany(CompanyDTO.CreateCompanyRequest dto, MultipartFile logoFile) {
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

        // Lưu entity để có ID
        CompanyEntity savedCompany = companyRepo.save(company);

        // Xử lý upload logo bất đồng bộ nếu có file
        if (logoFile != null && !logoFile.isEmpty()) {
            try {
                byte[] fileContent = logoFile.getBytes();
                String destinationPath = "companies/" + savedCompany.getId() + "/logos";

                asyncFileService.uploadAndAssociateFile(
                        fileContent,
                        logoFile.getOriginalFilename(),
                        logoFile.getContentType(),
                        destinationPath,
                        savedCompany.getId(),
                        companyLogoUpdater
                );
            } catch (IOException e) {
                throw new APIException(ErrorEnum.STORAGE_ERROR, "Lỗi khi đọc file logo: " + e.getMessage());
            }
        }

        return savedCompany.getId();
    }

    @Transactional
    @Override
    public void updateCompany(Integer id, CompanyDTO.UpdateCompanyRequest dto, MultipartFile logoFile) {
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

        // 2. Cập nhật các trường text
        copyUpdateFields(dto, company);
        company.setDirector(director);
        company.setUpdatedAt(LocalDateTime.now());
        company.setUpdatedBy(CommonUtils.getCurrentUserName());

        companyRepo.save(company);

        // 3. Xử lý upload logo mới nếu có
        if (logoFile != null && !logoFile.isEmpty()) {
            try {
                byte[] fileContent = logoFile.getBytes();
                String destinationPath = "companies/" + id + "/logos";

                asyncFileService.uploadAndAssociateFile(
                        fileContent,
                        logoFile.getOriginalFilename(),
                        logoFile.getContentType(),
                        destinationPath,
                        id,
                        companyLogoUpdater
                );
            } catch (IOException e) {
                throw new APIException(ErrorEnum.STORAGE_ERROR, "Lỗi khi đọc file logo: " + e.getMessage());
            }
        }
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
    public CompanyDTO.CompanyDetail getCompanyDetail(Integer id) {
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
        UsersDTO.UserSearchItemDTO directorDTO = new UsersDTO.UserSearchItemDTO(
                c.getDirector() != null ? c.getDirector().getId() : null,
                directorFullName,
                c.getDirector() != null ? c.getDirector().getUsername() : null,
                c.getDirector() != null ? c.getDirector().getAvatarUrl() : null
        );
        return new CompanyDTO.CompanyDetail(
                c.getId(),
                directorDTO,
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
    public CompanyDTO.ListCompanyResponse listCompanies() {
        var list = companyRepo.findByIsDeletedFalse().stream()
                .map(c -> new CompanyDTO.ListCompanyItem(
                        c.getId(),
                        c.getName(),
                        c.getTaxCode(),
                        c.getIndustry(),
                        c.getLogo()
                ))
                .collect(Collectors.toList());
        return new CompanyDTO.ListCompanyResponse(list);
    }


    /*--------- Helper copy fields ----------*/
    private static void copyCreateFields(CompanyDTO.CreateCompanyRequest src, CompanyEntity dst) {
        dst.setName(src.name());
        dst.setTaxCode(src.taxCode());
        dst.setAddress(src.address());
        dst.setPhone(src.phone());
        dst.setEmail(src.email());
        dst.setRepresentativeName(src.representativeName());
        dst.setEstablishedDate(src.establishedDate());
        dst.setIndustry(src.industry());
        dst.setWebsite(src.website());
        // Không copy logo ở đây, logo sẽ được cập nhật bất đồng bộ
    }

    private static void copyUpdateFields(CompanyDTO.UpdateCompanyRequest src, CompanyEntity dst) {
        dst.setName(src.name());
        dst.setTaxCode(src.taxCode());
        dst.setAddress(src.address());
        dst.setPhone(src.phone());
        dst.setEmail(src.email());
        dst.setRepresentativeName(src.representativeName());
        dst.setEstablishedDate(src.establishedDate());
        dst.setIndustry(src.industry());
        dst.setWebsite(src.website());
        // Không copy logo ở đây
    }
}
