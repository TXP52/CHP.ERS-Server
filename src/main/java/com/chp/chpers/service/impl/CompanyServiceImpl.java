// chp-cdc/chp-ers.server/CHP-CDC-CHP-ERS.Server-61e32690e6db178f1106ffb36679886be5e3096e/src/main/java/com/chp/chpers/service/impl/CompanyServiceImpl.java
package com.chp.chpers.service.impl;

import com.chp.chpers.common.constant.ErrorEnum;
import com.chp.chpers.common.event.category.CompanyCreatedEvent;
import com.chp.chpers.common.event.category.CompanyUpdatedEvent;
import com.chp.chpers.common.event.company.CompanyInfoUpdatedEvent;
import com.chp.chpers.common.event.user.UserPromotedEvent;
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
    @RequiresApproval(
            resourceCode = "COMPANY",
            descriptionTemplate = "Yêu cầu tạo công ty mới '{{name}}' do '{{director.fullName}}' quản lý",
            targetMethodName = "createCompany")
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

        eventPublisher.publishEvent(new UserPromotedEvent(
                this, dto.directorId(), CommonUtils.getCurrentUserName(),
                "Giám đốc công ty", savedCompany.getName(), "COMPANY", savedCompany.getId()
        ));

        return savedCompany.getId();
    }



    @Transactional
    @Override
    public void updateCompany(Integer id, CompanyDTO.UpdateCompanyRequest dto, MultipartFile logoFile) {
        CompanyEntity company = companyRepo.findByIdAndIsDeletedFalse(id);
        Integer oldDirectorId = company.getDirector() != null ? company.getDirector().getId() : null;

        if (company == null) {
            throw new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Không tìm thấy công ty với id: " + id);
        }

        // Kiểm tra xem mã số thuế mới có bị trùng với công ty khác không
        companyRepo.findByTaxCodeAndIsDeletedFalse(dto.taxCode()).ifPresent(existingCompany -> {
            if (!existingCompany.getId().equals(id)) {
                throw new APIException(ErrorEnum.COMPANY_EXIST, "Công ty với mã số thuế '" + dto.taxCode() + "' đã tồn tại.");
            }
        });

        // Kiểm tra sự tồn tại của giám đốc
        UserEntity director = userRepo.findById(dto.directorId())
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Không tìm thấy directorId: " + dto.directorId()));

        // --- Bắt đầu luồng xử lý đã sửa lỗi ---

        // 1. Ghi lại lịch sử thay đổi của trạng thái cũ
        ObjectNode snap = CommonUtils.toCompanySnapshot(company);
        ArrayNode newHistory = CommonUtils.appendHistory(company.getHistory(), snap);
        company.setHistory(newHistory);

        // Lưu lại tên cũ để dùng cho việc phát sự kiện
        String oldName = company.getName();

        // 2. Cập nhật các trường thông tin văn bản từ DTO
        copyUpdateFields(dto, company);
        company.setDirector(director);
        company.setUpdatedAt(LocalDateTime.now());
        company.setUpdatedBy(CommonUtils.getCurrentUserName());

        // 3. Xử lý file logo
        if (logoFile != null && !logoFile.isEmpty()) {
            // Nếu có file mới, KHÔNG set logo về null.
            // Cứ lưu các thông tin khác trước.
            companyRepo.save(company);

            // Sau đó, bắt đầu quá trình upload bất đồng bộ.
            // Tác vụ này sẽ tự cập nhật URL vào DB sau khi hoàn tất.
            try {
                byte[] fileContent = logoFile.getBytes();
                String destinationPath = fileLocationHelper.generateDestinationPath("companies", id, company.getName(), "logos");
                String newFileName = fileLocationHelper.generateNewFileName("COMPANY", id, "logo", logoFile);

                asyncFileService.uploadAndAssociateFile(
                        fileContent,
                        newFileName,
                        logoFile.getContentType(),
                        destinationPath,
                        id,
                        companyLogoUpdater
                );
            } catch (IOException e) {
                throw new APIException(ErrorEnum.STORAGE_ERROR, "Lỗi khi đọc file logo: " + e.getMessage());
            }
        } else {
            // Nếu không có file mới, chỉ cần cập nhật URL từ DTO (nếu có) và lưu lại.
            company.setLogo(dto.logo());
            companyRepo.save(company);
        }

        // 4. Phát sự kiện sau khi các thay đổi đã được xử lý
        eventPublisher.publishEvent(new CompanyUpdatedEvent(this, company.getId(), oldName, company.getName()));
        eventPublisher.publishEvent(new CompanyInfoUpdatedEvent(this, id, CommonUtils.getCurrentUserName()));

        if (dto.directorId() != null && !dto.directorId().equals(oldDirectorId)) {
            eventPublisher.publishEvent(new UserPromotedEvent(
                    this, dto.directorId(), CommonUtils.getCurrentUserName(),
                    "Giám đốc công ty", company.getName(), "COMPANY", company.getId()
            ));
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
        dst.setLogo(src.logo());
    }
}