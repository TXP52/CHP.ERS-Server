package com.chp.chpers.controller;

import com.chp.chpers.common.dto.APIResponse;
import com.chp.chpers.common.exception.APIException;
import com.chp.chpers.config.security.authz.annotations.resources.ProfileManagementPermissions; // Import mới
import com.chp.chpers.dto.CertificateDTO;
import com.chp.chpers.model.PaginatedResponse;
import com.chp.chpers.service.CertificateService;
import com.chp.chpers.util.CommonUtils;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/users/{userId}/certificates")
@RequiredArgsConstructor
@Tag(name = "Quản lý Chứng chỉ Nhân viên", description = "APIs cho Chứng chỉ, bằng cấp của nhân viên")
public class CertificateController {

    private final CertificateService certificateService;
    private final ObjectMapper objectMapper;

    @PostMapping(consumes = {MediaType.MULTIPART_FORM_DATA_VALUE})
    @Operation(summary = "Tạo mới chứng chỉ cho người dùng (kèm file upload nếu có)")
    @PreAuthorize("@ownerPerm.checkProfilePermission(#userId, 'CERTIFICATE', T(com.chp.chpers.common.constant.OpEnum).CREATE)")
    public ResponseEntity<APIResponse<Integer>> createCertificate(
            @RequestParam(required = false) Integer userId,
            @RequestPart("data") String certificateDtoString,
            @RequestPart(value = "file", required = false) MultipartFile file) {
        try {
            CertificateDTO.CreateCertificateRequest req = objectMapper.readValue(
                    certificateDtoString,
                    CertificateDTO.CreateCertificateRequest.class
            );
            Integer certificateId = certificateService.createCertificate(req, file);
            return APIResponse.build(certificateId, "Tạo chứng chỉ thành công. File (nếu có) sẽ được tải lên trong nền.");
        } catch (Exception e) {
            throw new APIException("Dữ liệu JSON không hợp lệ: " + e.getMessage());
        }
    }

    @PutMapping(value = "/{id}", consumes = {MediaType.MULTIPART_FORM_DATA_VALUE})
    @Operation(summary = "Cập nhật thông tin chứng chỉ (kèm file upload nếu có)")
    @PreAuthorize("@ownerPerm.checkProfilePermission(#userId, 'CERTIFICATE', T(com.chp.chpers.common.constant.OpEnum).UPDATE)")
    public ResponseEntity<APIResponse<Void>> updateCertificate(
            @PathVariable Integer userId,
            @PathVariable Integer id,
            @RequestPart("data") String certificateDtoString,
            @RequestPart(value = "file", required = false) MultipartFile file) {
        try {
            CertificateDTO.UpdateCertificateRequest req = objectMapper.readValue(
                    certificateDtoString,
                    CertificateDTO.UpdateCertificateRequest.class
            );
            certificateService.updateCertificate(id, req, file);
            return APIResponse.build(null, "Cập nhật chứng chỉ thành công.");
        } catch (Exception e) {
            throw new APIException("Dữ liệu JSON không hợp lệ: " + e.getMessage());
        }
    }

    @GetMapping("/{id}")
    @PreAuthorize("@ownerPerm.checkProfilePermission(#userId, 'CERTIFICATE', T(com.chp.chpers.common.constant.OpEnum).READ)")
    public ResponseEntity<APIResponse<CertificateDTO.CertificateDetail>> getCertificateDetail(@RequestParam(required = false) Integer userId, @PathVariable Integer id) {
        CertificateDTO.CertificateDetail detail = certificateService.getCertificateDetail(id);
        return APIResponse.build(detail);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Xóa (soft delete) một chứng chỉ")
    @PreAuthorize("@ownerPerm.checkProfilePermission(#userId, 'CERTIFICATE', T(com.chp.chpers.common.constant.OpEnum).DELETE)")
    public ResponseEntity<APIResponse<Void>> deleteCertificate(@RequestParam(required = false) Integer userId, @PathVariable Integer id) {
        certificateService.deleteCertificate(id);
        return APIResponse.build(null, "Xóa chứng chỉ thành công.");
    }

    @GetMapping("")
    @Operation(summary = "Lấy danh sách chứng chỉ của một người dùng (phân trang, sắp xếp)")
    @PreAuthorize("@ownerPerm.checkProfilePermission(#userId, 'CERTIFICATE', T(com.chp.chpers.common.constant.OpEnum).READ)")
    public ResponseEntity<APIResponse<PaginatedResponse<CertificateDTO.CertificateListItem>>> listCertificatesByUser(
            @PathVariable Integer userId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "issueDate") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir) {
        PaginatedResponse<CertificateDTO.CertificateListItem> responsePage =
                certificateService.listCertificatesByUser(userId, sortBy, sortDir, page, size);
        return APIResponse.build(responsePage);
    }

    @GetMapping("/search")
    @Operation(summary = "Tìm kiếm trong danh sách chứng chỉ của một người dùng")
    @PreAuthorize("@ownerPerm.checkProfilePermission(#userId, 'CERTIFICATE', T(com.chp.chpers.common.constant.OpEnum).READ)")
    public ResponseEntity<APIResponse<PaginatedResponse<CertificateDTO.CertificateListItem>>> searchCertificatesByUser(
            @PathVariable Integer userId,
            @RequestParam(required = false) String searchTerm,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "issueDate") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir) {
        PaginatedResponse<CertificateDTO.CertificateListItem> responsePage =
                certificateService.listCertificatesByUser(userId, searchTerm, sortBy, sortDir, page, size);
        return APIResponse.build(responsePage);
    }

    @GetMapping("/user-skill/{userSkillId}")
    @Operation(summary = "Lấy danh sách chứng chỉ liên quan đến một kỹ năng của nhân viên")
    @PreAuthorize("@ownerPerm.checkProfilePermission(#userId, 'CERTIFICATE', T(com.chp.chpers.common.constant.OpEnum).READ)")
    public ResponseEntity<APIResponse<PaginatedResponse<CertificateDTO.CertificateListItem>>> listCertificatesByUserSkill(
            @RequestParam(required = false) Integer userId,
            @PathVariable Integer userSkillId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "userCertificate.issueDate") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir) {
        PaginatedResponse<CertificateDTO.CertificateListItem> responsePage =
                certificateService.listCertificatesByUserSkill(userSkillId, sortBy, sortDir, page, size);
        return APIResponse.build(responsePage);
    }

    @GetMapping("/me/search")
    @Operation(summary = "Tìm kiếm trong danh sách chứng chỉ của người dùng hiện tại (dùng token)")
    public ResponseEntity<APIResponse<PaginatedResponse<CertificateDTO.CertificateListItem>>> searchMyCertificates(
            @RequestParam(required = false) String searchTerm,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "issueDate") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir) {

        Integer currentUserId = CommonUtils.getCurrentUserId();
        PaginatedResponse<CertificateDTO.CertificateListItem> responsePage =
                certificateService.listCertificatesByUser(currentUserId, searchTerm, sortBy, sortDir, page, size);

        return APIResponse.build(responsePage);
    }
}