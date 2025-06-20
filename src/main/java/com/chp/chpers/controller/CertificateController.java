package com.chp.chpers.controller;

import com.chp.chpers.common.dto.APIResponse;
import com.chp.chpers.common.exception.APIException;
import com.chp.chpers.dto.CertificateDTO;
import com.chp.chpers.model.PaginatedResponse;
import com.chp.chpers.service.CertificateService;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/certificates")
@RequiredArgsConstructor
@Tag(name = "Quản lý Chứng chỉ cá nhân", description = "APIs cho Chứng chỉ của Người dùng")
public class CertificateController {

    private final CertificateService certificateService;
    private final ObjectMapper objectMapper;


    @PostMapping(consumes = {MediaType.MULTIPART_FORM_DATA_VALUE})
    @Operation(summary = "Tạo mới chứng chỉ cho người dùng (kèm file upload trong nền)")
    public ResponseEntity<APIResponse<Integer>> createCertificate(
            @RequestPart("data") String certificateDtoString,
            @RequestPart(value = "file", required = false) MultipartFile file) {
        try {
            CertificateDTO.CreateCertificateRequest req = objectMapper.readValue(
                    certificateDtoString,
                    CertificateDTO.CreateCertificateRequest.class
            );

            // Logic xử lý vẫn như cũ
            Integer id = certificateService.createCertificate(req, file);

            APIResponse<Integer> response = new APIResponse<>();
            response.setSuccess(true);
            response.setMessage("Tạo chứng chỉ thành công. File (nếu có) sẽ được tải lên trong nền.");
            response.setData(id);

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            throw new APIException("Dữ liệu không hợp lệ: " + e.getMessage());
        }
    }

    @PutMapping(value = "/{id}", consumes = {MediaType.MULTIPART_FORM_DATA_VALUE})
    @Operation(summary = "Cập nhật thông tin chứng chỉ (kèm file upload nếu có)")
    public ResponseEntity<APIResponse<Void>> updateCertificate(
            @PathVariable Integer id,
            @RequestPart("data") String certificateDtoString,
            @RequestPart(value = "file", required = false) MultipartFile file) {
        try {
            CertificateDTO.UpdateCertificateRequest req = objectMapper.readValue(
                    certificateDtoString,
                    CertificateDTO.UpdateCertificateRequest.class
            );
            certificateService.updateCertificate(id, req, file);
            APIResponse<Void> response = new APIResponse<>();
            response.setSuccess(true);
            response.setMessage("Cập nhật chứng chỉ thành công.");
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            throw new APIException("Dữ liệu không hợp lệ: " + e.getMessage());
        }
    }

    @GetMapping("/{id}")
    @Operation(summary = "Lấy chi tiết chứng chỉ")
    public ResponseEntity<APIResponse<CertificateDTO.CertificateDetail>> getCertificateDetail(@PathVariable Integer id) {
        CertificateDTO.CertificateDetail detail = certificateService.getCertificateDetail(id);
        return APIResponse.build(detail);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Xóa (soft delete) chứng chỉ")
    public ResponseEntity<APIResponse<Void>> deleteCertificate(@PathVariable Integer id) {
        certificateService.deleteCertificate(id);
        APIResponse<Void> response = new APIResponse<>();
        response.setSuccess(true);
        response.setMessage("Xóa chứng chỉ thành công.");
        return ResponseEntity.ok(response);
    }

    @GetMapping("/user/{userId}")
    @Operation(summary = "Lấy danh sách chứng chỉ của một người dùng (phân trang)")
    public ResponseEntity<APIResponse<PaginatedResponse<CertificateDTO.CertificateListItem>>> listCertificatesByUser(
            @PathVariable Integer userId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "issueDate") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir) {
        PaginatedResponse<CertificateDTO.CertificateListItem> respPage =
                certificateService.listCertificatesByUser(userId, sortBy, sortDir, page, size);
        return APIResponse.build(respPage);
    }

    @GetMapping("/user-skill/{userSkillId}")
    @Operation(summary = "Lấy danh sách chứng chỉ liên quan đến một UserSkill (phân trang)")
    public ResponseEntity<APIResponse<PaginatedResponse<CertificateDTO.CertificateListItem>>> listCertificatesByUserSkill(
            @PathVariable Integer userSkillId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "userCertificate.issueDate") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir) {
        PaginatedResponse<CertificateDTO.CertificateListItem> respPage =
                certificateService.listCertificatesByUserSkill(userSkillId, sortBy, sortDir, page, size);
        return APIResponse.build(respPage);
    }

    @GetMapping("/user/{userId}/search")
    @Operation(summary = "Lấy danh sách chứng chỉ của một người dùng (phân trang, tìm kiếm)")
    public ResponseEntity<APIResponse<PaginatedResponse<CertificateDTO.CertificateListItem>>> listCertificatesByUser(
            @PathVariable Integer userId,
            @RequestParam(required = false) String search, // Thêm tham số
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "issueDate") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir) {
        PaginatedResponse<CertificateDTO.CertificateListItem> respPage =
                certificateService.listCertificatesByUser(userId, search, sortBy, sortDir, page, size); // Truyền search vào
        return APIResponse.build(respPage);
    }
}