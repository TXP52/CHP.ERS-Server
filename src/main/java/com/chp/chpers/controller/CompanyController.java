package com.chp.chpers.controller;

import com.chp.chpers.common.dto.APIResponse;
import com.chp.chpers.common.exception.APIException;
import com.chp.chpers.common.exception.InputValidationException;
import com.chp.chpers.dto.CompanyDTO;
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
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.Set;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/companies")
@RequiredArgsConstructor
@Tag(name = "Quản lý công ty", description = "API CRUD cho công ty")
public class CompanyController {

    private final CompanyService companyService;
    private final ObjectMapper objectMapper;
    private final Validator validator;

    @PostMapping(consumes = {MediaType.MULTIPART_FORM_DATA_VALUE})
    @Operation(summary = "Tạo mới công ty (kèm upload logo)")
    public ResponseEntity<APIResponse<Integer>> createCompany(
            @RequestPart("data") String companyDtoString,
            @RequestPart(value = "logo", required = false) MultipartFile logoFile) {
        try {
            // Chuyển đổi chuỗi JSON thành DTO
            CompanyDTO.CreateCompanyRequest req = objectMapper.readValue(companyDtoString, CompanyDTO.CreateCompanyRequest.class);

            // Xác thực DTO thủ công
            Set<ConstraintViolation<CompanyDTO.CreateCompanyRequest>> violations = validator.validate(req);
            if (!violations.isEmpty()) {
                throw new InputValidationException(
                        violations.stream().collect(Collectors.toMap(v -> v.getPropertyPath().toString(), ConstraintViolation::getMessage))
                );
            }

            Integer id = companyService.createCompany(req, logoFile);
            APIResponse<Integer> resp = new APIResponse<>();
            resp.setSuccess(true);
            resp.setMessage("Tạo công ty thành công. Logo (nếu có) sẽ được tải lên trong nền.");
            resp.setData(id);
            return ResponseEntity.ok(resp);

        } catch (JsonProcessingException e) {
            throw new APIException("Dữ liệu JSON trong part 'data' không hợp lệ: " + e.getMessage());
        }
    }

    @PutMapping(value = "/{id}", consumes = {MediaType.MULTIPART_FORM_DATA_VALUE})
    @Operation(summary = "Cập nhật công ty (kèm upload logo mới)")
    public ResponseEntity<APIResponse<Void>> updateCompany(
            @PathVariable Integer id,
            @RequestPart("data") String companyDtoString,
            @RequestPart(value = "logo", required = false) MultipartFile logoFile) {
        try {
            // Chuyển đổi chuỗi JSON thành DTO
            CompanyDTO.UpdateCompanyRequest req = objectMapper.readValue(companyDtoString, CompanyDTO.UpdateCompanyRequest.class);

            // Xác thực DTO thủ công
            Set<ConstraintViolation<CompanyDTO.UpdateCompanyRequest>> violations = validator.validate(req);
            if (!violations.isEmpty()) {
                throw new InputValidationException(
                        violations.stream().collect(Collectors.toMap(v -> v.getPropertyPath().toString(), ConstraintViolation::getMessage))
                );
            }

            companyService.updateCompany(id, req, logoFile);
            APIResponse<Void> resp = new APIResponse<>();
            resp.setSuccess(true);
            resp.setMessage("Cập nhật công ty thành công.");
            return ResponseEntity.ok(resp);

        } catch (JsonProcessingException e) {
            throw new APIException("Dữ liệu JSON trong part 'data' không hợp lệ: " + e.getMessage());
        }
    }

    // Các endpoint còn lại không đổi
    @DeleteMapping("/{id}")
    @Operation(summary = "Vô hiệu hoá công ty (soft delete)")
    public ResponseEntity<APIResponse<Void>> disableCompany(@PathVariable Integer id) {
        companyService.disableCompany(id);
        APIResponse<Void> resp = new APIResponse<>();
        resp.setSuccess(true);
        resp.setMessage("Vô hiệu hoá công ty thành công");
        return ResponseEntity.ok(resp);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Chi tiết công ty")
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
