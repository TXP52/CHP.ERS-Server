// chp-cdc/chp-ers.server/CHP-CDC-CHP-ERS.Server-61e32690e6db178f1106ffb36679886be5e3096e/src/main/java/com/chp/chpers/controller/CompanyController.java
package com.chp.chpers.controller;

import com.chp.chpers.common.constant.ErrorEnum;
import com.chp.chpers.common.dto.APIResponse;
import com.chp.chpers.common.exception.APIException;
import com.chp.chpers.common.exception.InputValidationException;
import com.chp.chpers.common.util.CommonUtil;
import com.chp.chpers.config.security.authz.annotations.resources.CompanyPermissions; // Import mới
import com.chp.chpers.dto.CompanyDTO;
import com.chp.chpers.dto.UsersDTO; // Thêm import
import com.chp.chpers.entity.UserEntity;
import com.chp.chpers.repository.CompanyRepository;
import com.chp.chpers.repository.UserRepository;
import com.chp.chpers.service.CompanyService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.Set;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/companies")
@RequiredArgsConstructor
@Tag(name = "Quản lý Công ty", description = "API CRUD cho công ty")
public class CompanyController {

    private final CompanyService companyService;
    private final ObjectMapper objectMapper;
    private final Validator validator;
    private final CompanyRepository companyRepo;
    private final UserRepository userRepo;

    @PostMapping(consumes = {MediaType.MULTIPART_FORM_DATA_VALUE})
    @Operation(summary = "Tạo mới công ty (Yêu cầu chờ phê duyệt, kèm upload logo)")
    @CompanyPermissions.CanCreate
    public ResponseEntity<APIResponse<Integer>> createCompany(
            @RequestPart("data") String companyDtoString,
            @RequestPart(value = "logo", required = false) MultipartFile logoFile) {
        try {
            CompanyDTO.CreateCompanyRequest req = objectMapper.readValue(companyDtoString, CompanyDTO.CreateCompanyRequest.class);

            Set<ConstraintViolation<CompanyDTO.CreateCompanyRequest>> violations = validator.validate(req);
            if (!violations.isEmpty()) {
                throw new InputValidationException(
                        violations.stream().collect(Collectors.toMap(v -> v.getPropertyPath().toString(), ConstraintViolation::getMessage))
                );
            }

            if (companyRepo.existsByTaxCodeAndIsDeletedFalse(req.taxCode())) {
                throw new APIException(ErrorEnum.COMPANY_EXIST, "Công ty với mã số thuế '" + req.taxCode() + "' đã tồn tại.");
            }

            UserEntity director = userRepo.findById(req.directorId())
                    .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Không tìm thấy Director ID: " + req.directorId()));

            var directorDto = new UsersDTO.UserSearchItemDTO(
                    director.getId(),
                    director.getUsername(),
                    CommonUtil.generateFullName(director.getUserInfo()),
                    director.getAvatarUrl()
            );

            var payload = new CompanyDTO.CreateCompanyPayload(
                    req.directorId(), req.name(), req.taxCode(), req.address(), req.phone(), req.email(), req.logo(),
                    req.representativeName(), req.establishedDate(), req.industry(), req.website(), directorDto
            );

            Integer id = companyService.createCompany(payload);

            return APIResponse.build(id, "Yêu cầu tạo công ty đã được gửi đi.");

        } catch (JsonProcessingException e) {
            throw new APIException("Dữ liệu JSON trong part 'data' không hợp lệ: " + e.getMessage());
        }
    }

    @PutMapping(value = "/{id}", consumes = {MediaType.MULTIPART_FORM_DATA_VALUE})
    @Operation(summary = "Cập nhật công ty (kèm upload logo mới)")
    @CompanyPermissions.CanUpdate
    public ResponseEntity<APIResponse<Void>> updateCompany(
            @PathVariable Integer id,
            @RequestPart("data") String companyDtoString,
            @RequestPart(value = "logo", required = false) MultipartFile logoFile) {
        try {
            CompanyDTO.UpdateCompanyRequest req = objectMapper.readValue(companyDtoString, CompanyDTO.UpdateCompanyRequest.class);

            Set<ConstraintViolation<CompanyDTO.UpdateCompanyRequest>> violations = validator.validate(req);
            if (!violations.isEmpty()) {
                throw new InputValidationException(
                        violations.stream().collect(Collectors.toMap(v -> v.getPropertyPath().toString(), ConstraintViolation::getMessage))
                );
            }

            companyService.updateCompany(id, req, logoFile);
            return APIResponse.build(null, "Cập nhật công ty thành công.");

        } catch (JsonProcessingException e) {
            throw new APIException("Dữ liệu JSON trong part 'data' không hợp lệ: " + e.getMessage());
        }
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Vô hiệu hoá công ty (soft delete)")
    @CompanyPermissions.CanDelete
    public ResponseEntity<APIResponse<Void>> disableCompany(@PathVariable Integer id) {
        companyService.disableCompany(id);
        return APIResponse.build(null, "Vô hiệu hoá công ty thành công.");
    }

    @GetMapping("/{id}")
    @Operation(summary = "Chi tiết công ty")
    @PreAuthorize("@membershipPerm.canViewCompany(#id) or @perm.check('COMPANY', T(com.chp.chpers.common.constant.OpEnum).READ)")
    public ResponseEntity<APIResponse<CompanyDTO.CompanyDetail>> getCompanyDetail(@PathVariable Integer id) {
        CompanyDTO.CompanyDetail detail = companyService.getCompanyDetail(id);
        return APIResponse.build(detail);
    }

    @GetMapping
    @Operation(summary = "Danh sách công ty chưa xóa")
    public ResponseEntity<APIResponse<CompanyDTO.ListCompanyResponse>> listCompanies() {
        CompanyDTO.ListCompanyResponse list = companyService.listCompanies();
        return APIResponse.build(list);
    }
}