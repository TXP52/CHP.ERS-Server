package com.chp.chpers.controller;

import com.chp.chpers.common.dto.APIResponse;
import com.chp.chpers.config.security.authz.annotations.resources.UserPermissions; // Giả sử có quyền USER:READ_PROFILE, USER:UPDATE_PROFILE
import com.chp.chpers.dto.CertificateDTO;
import com.chp.chpers.model.PaginatedResponse;
import com.chp.chpers.service.CertificateService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize; // Để kiểm tra quyền cụ thể hơn
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/certificates") // Đổi base path để rõ ràng hơn
@RequiredArgsConstructor
@Tag(name = "Quản lý Chứng chỉ cá nhân", description = "APIs cho Chứng chỉ của Người dùng")
public class CertificateController {

    private final CertificateService certificateService;

    @PostMapping
    @Operation(summary = "Tạo mới chứng chỉ cho người dùng (thường là người dùng hiện tại)")
    // Cần quyền để người dùng tự cập nhật hồ sơ của họ, hoặc admin tạo cho người khác
    // @PreAuthorize("@perm.check('PROFILE', T(com.chp.chpers.common.constant.OpEnum).UPDATE) or hasRole('ADMIN')") // Ví dụ quyền
    public ResponseEntity<APIResponse<Integer>> createCertificate(
            @Valid @RequestBody CertificateDTO.CreateCertificateRequest req) {
        // Service sẽ lấy current user nếu userId trong DTO không phải là của admin đang tạo cho người khác
        Integer id = certificateService.createCertificate(req);
        return APIResponse.build(id);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Cập nhật thông tin chứng chỉ")
    // @PreAuthorize("@perm.check('PROFILE', T(com.chp.chpers.common.constant.OpEnum).UPDATE) or hasRole('ADMIN')")
    public ResponseEntity<APIResponse<Void>> updateCertificate(
            @PathVariable Integer id,
            @Valid @RequestBody CertificateDTO.UpdateCertificateRequest req) {
        // Service cần kiểm tra xem người dùng hiện tại có quyền cập nhật certificate này không
        certificateService.updateCertificate(id, req);
        APIResponse<Void> response = new APIResponse<>();
        response.setSuccess(true);
        response.setMessage("Cập nhật chứng chỉ thành công.");
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Lấy chi tiết chứng chỉ")
    // @PreAuthorize("@perm.check('PROFILE', T(com.chp.chpers.common.constant.OpEnum).READ) or hasRole('ADMIN')")
    public ResponseEntity<APIResponse<CertificateDTO.CertificateDetail>> getCertificateDetail(@PathVariable Integer id) {
        CertificateDTO.CertificateDetail detail = certificateService.getCertificateDetail(id);
        return APIResponse.build(detail);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Xóa (soft delete) chứng chỉ")
    // @PreAuthorize("@perm.check('PROFILE', T(com.chp.chpers.common.constant.OpEnum).UPDATE) or hasRole('ADMIN')")
    public ResponseEntity<APIResponse<Void>> deleteCertificate(@PathVariable Integer id) {
        certificateService.deleteCertificate(id);
        APIResponse<Void> response = new APIResponse<>();
        response.setSuccess(true);
        response.setMessage("Xóa chứng chỉ thành công.");
        return ResponseEntity.ok(response);
    }

    @GetMapping("/user/{userId}")
    @Operation(summary = "Lấy danh sách chứng chỉ của một người dùng (phân trang)")
    // @PreAuthorize("(#userId == authentication.principal.id and @perm.check('PROFILE', T(com.chp.chpers.common.constant.OpEnum).READ)) or hasRole('ADMIN')")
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
    // @PreAuthorize("@perm.check('PROFILE', T(com.chp.chpers.common.constant.OpEnum).READ) or hasRole('ADMIN')") // Cần kiểm tra userSkillId này có thuộc user đang xem/admin
    public ResponseEntity<APIResponse<PaginatedResponse<CertificateDTO.CertificateListItem>>> listCertificatesByUserSkill(
            @PathVariable Integer userSkillId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "userCertificate.issueDate") String sortBy, // Sửa sortBy cho phù hợp
            @RequestParam(defaultValue = "desc") String sortDir) {
        PaginatedResponse<CertificateDTO.CertificateListItem> respPage =
                certificateService.listCertificatesByUserSkill(userSkillId, sortBy, sortDir, page, size);
        return APIResponse.build(respPage);
    }
}