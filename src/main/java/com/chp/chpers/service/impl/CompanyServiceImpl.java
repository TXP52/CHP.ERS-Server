// chp-cdc/chp-ers.server/CHP-CDC-CHP-ERS.Server-61e32690e6db178f1106ffb36679886be5e3096e/src/main/java/com/chp/chpers/service/impl/CompanyServiceImpl.java
package com.chp.chpers.service.impl;

import com.chp.chpers.common.constant.ErrorEnum;
import com.chp.chpers.common.event.category.CompanyCreatedEvent;
import com.chp.chpers.common.event.category.CompanyUpdatedEvent;
import com.chp.chpers.common.event.company.CompanyInfoUpdatedEvent;
import com.chp.chpers.common.exception.APIException;
import com.chp.chpers.common.exception.ApprovalPendingException;
import com.chp.chpers.config.approval.RequiresApproval;
import com.chp.chpers.dto.CompanyDTO;
import com.chp.chpers.dto.UsersDTO;
import com.chp.chpers.entity.CompanyEntity;
import com.chp.chpers.entity.UserEntity;
import com.chp.chpers.repository.CompanyRepository;
import com.chp.chpers.repository.UserRepository;
import com.chp.chpers.service.AsyncFileService;
import com.chp.chpers.service.CompanyService;
import com.chp.chpers.util.CommonUtils;
import com.chp.chpers.util.FileLocationHelper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.stream.Collectors;

@Service
public class CompanyServiceImpl implements CompanyService {

    private final CompanyRepository companyRepo;
    private final UserRepository userRepo;
    private final AsyncFileService asyncFileService;
    private final FileLocationHelper fileLocationHelper;
    private final BiConsumer<Integer, String> companyLogoUpdater;
    private final ApplicationEventPublisher eventPublisher;


    public CompanyServiceImpl(CompanyRepository companyRepo, UserRepository userRepo, AsyncFileService asyncFileService, FileLocationHelper fileLocationHelper, ApplicationEventPublisher eventPublisher) {
        this.companyRepo = companyRepo;
        this.userRepo = userRepo;
        this.asyncFileService = asyncFileService;
        this.fileLocationHelper = fileLocationHelper;
        this.eventPublisher = eventPublisher;

        this.companyLogoUpdater = (companyId, logoUrl) -> {
            this.companyRepo.findById(companyId).ifPresent(company -> {
                company.setLogo(logoUrl);
                this.companyRepo.save(company);
            });
        };
    }

    @Override
    @Transactional(noRollbackFor = ApprovalPendingException.class)
    // <<< BẮT ĐẦU THAY ĐỔI: Cập nhật template description >>>
    @RequiresApproval(
            resourceCode = "COMPANY",
            descriptionTemplate = "Yêu cầu tạo công ty mới '{{name}}' do '{{director.fullName}}' quản lý",
            targetMethodName = "createCompany")
    // <<< KẾT THÚC THAY ĐỔI >>>
    public Integer createCompany(CompanyDTO.CreateCompanyPayload dto) {

        if (companyRepo.existsByTaxCodeAndIsDeletedFalse(dto.taxCode())) {
            throw new APIException(ErrorEnum.COMPANY_EXIST, "Công ty với mã số thuế '" + dto.taxCode() + "' đã tồn tại.");
        }

        UserEntity director = userRepo.findById(dto.directorId())
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND,
                        "Không tìm thấy directorId: " + dto.directorId()));

        CompanyEntity company = new CompanyEntity();
        copyCreateFieldsFromPayload(dto, company);
        company.setDirector(director);
        company.setCreatedAt(LocalDateTime.now());
        company.setCreatedBy(CommonUtils.getCurrentUserName());
        company.setIsDeleted(false);
        company.setHistory(CommonUtils.MAPPER.createArrayNode());

        CompanyEntity savedCompany = companyRepo.save(company);

        String actorUsername = CommonUtils.getCurrentUserName() != null ? CommonUtils.getCurrentUserName() : "SYSTEM";
        eventPublisher.publishEvent(new CompanyCreatedEvent(this, savedCompany.getId(), savedCompany.getName(), actorUsername));

        return savedCompany.getId();
    }


    @Transactional
    @Override
    public void updateCompany(Integer id, CompanyDTO.UpdateCompanyRequest dto, MultipartFile logoFile) {
        CompanyEntity company = companyRepo.findByIdAndIsDeletedFalse(id);
        if (company == null) {
            throw new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Không tìm thấy công ty với id: " + id);
        }

        // Tìm kiếm xem có công ty nào khác (chưa bị xóa) đã sử dụng mã số thuế này chưa.
        Optional<CompanyEntity> companyWithSameTaxCode = companyRepo.findByTaxCodeAndIsDeletedFalse(dto.taxCode());

        // Nếu tìm thấy một công ty có cùng mã số thuế
        if (companyWithSameTaxCode.isPresent()) {
            // Lấy công ty đó ra
            CompanyEntity existingCompany = companyWithSameTaxCode.get();
            // Chỉ báo lỗi nếu ID của công ty tìm được khác với ID của công ty đang cập nhật.
            // Điều này cho phép cập nhật các thông tin khác của công ty mà không thay đổi mã số thuế.
            if (!existingCompany.getId().equals(id)) {
                throw new APIException(ErrorEnum.COMPANY_EXIST, "Công ty với mã số thuế '" + dto.taxCode() + "' đã tồn tại.");
            }
        }

        UserEntity director = userRepo.findById(dto.directorId())
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Không tìm thấy directorId: " + dto.directorId()));

        ObjectNode snap = CommonUtils.toCompanySnapshot(company);
        ArrayNode newHistory = CommonUtils.appendHistory(company.getHistory(), snap);
        company.setHistory(newHistory);

        copyUpdateFields(dto, company);
        company.setDirector(director);
        company.setUpdatedAt(LocalDateTime.now());
        company.setUpdatedBy(CommonUtils.getCurrentUserName());
        companyRepo.save(company);
        String oldName = company.getName();
        eventPublisher.publishEvent(new CompanyUpdatedEvent(
                this,
                company.getId(),
                oldName,
                company.getName()
        ));
        eventPublisher.publishEvent(new CompanyInfoUpdatedEvent(this, id, CommonUtils.getCurrentUserName()));


        if (logoFile != null && !logoFile.isEmpty()) {
            try {
                byte[] fileContent = logoFile.getBytes();

                // === SỬ DỤNG HELPER ===
                String destinationPath = fileLocationHelper.generateDestinationPath(
                        "companies",
                        id,
                        company.getName(),
                        "logos"
                );
                String newFileName = fileLocationHelper.generateNewFileName(
                        "COMPANY",
                        id,
                        "logo",
                        logoFile
                );

                asyncFileService.uploadAndAssociateFile(
                        fileContent,
                        newFileName, // <-- Dùng tên file mới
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


    @Override
    @Transactional(noRollbackFor = ApprovalPendingException.class)
    @RequiresApproval(
            resourceCode = "COMPANY",
            descriptionTemplate = "Yêu cầu vô hiệu hóa công ty",
            targetMethodName = "disableCompany")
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
                c.getDirector() != null ? c.getDirector().getUsername() : null,
                directorFullName,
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
    // <<< THAY ĐỔI: Đổi tên phương thức để rõ ràng hơn >>>
    private static void copyCreateFieldsFromPayload(CompanyDTO.CreateCompanyPayload src, CompanyEntity dst) {
        dst.setName(src.name());
        dst.setTaxCode(src.taxCode());
        dst.setAddress(src.address());
        dst.setPhone(src.phone());
        dst.setEmail(src.email());
        dst.setRepresentativeName(src.representativeName());
        dst.setEstablishedDate(src.establishedDate());
        dst.setIndustry(src.industry());
        dst.setWebsite(src.website());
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
    }
}