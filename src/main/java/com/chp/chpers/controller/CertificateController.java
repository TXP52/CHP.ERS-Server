package com.chp.chpers.controller;

import com.chp.chpers.common.dto.APIResponse;
import com.chp.chpers.dto.CertificateDTO;
import com.chp.chpers.model.PaginatedResponse;
import com.chp.chpers.service.CertificateService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/certificates")
@RequiredArgsConstructor
@Tag(name = "Quản lý Chứng chỉ cá nhân", description = "APIs cho Chứng chỉ của Người dùng")
public class CertificateController {

    private final CertificateService certificateService;

    @PostMapping
    @Operation(summary = "Tạo mới chứng chỉ cho người dùng")
    public ResponseEntity<APIResponse<Integer>> createCertificate(
            @Valid @RequestBody CertificateDTO.CreateCertificateRequest req) {
        Integer id = certificateService.createCertificate(req);
        return APIResponse.build(id);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Cập nhật thông tin chứng chỉ")
    public ResponseEntity<APIResponse<Void>> updateCertificate(
            @PathVariable Integer id,
            @Valid @RequestBody CertificateDTO.UpdateCertificateRequest req) {
        certificateService.updateCertificate(id, req);
        APIResponse<Void> response = new APIResponse<>();
        response.setSuccess(true);
        response.setMessage("Cập nhật chứng chỉ thành công.");
        return ResponseEntity.ok(response);
    }

    // Các endpoint còn lại (GET, DELETE, LIST) không có thay đổi về signature
    // ...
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
}