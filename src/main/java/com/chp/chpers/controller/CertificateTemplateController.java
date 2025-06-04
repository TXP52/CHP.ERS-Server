package com.chp.chpers.controller;

import com.chp.chpers.common.dto.APIResponse;
import com.chp.chpers.dto.CertificateTemplateDTO;
import com.chp.chpers.model.PaginatedResponse;
import com.chp.chpers.service.CertificateTemplateService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Set;

@RestController
@RequestMapping("/api/v1/certificate-templates")
@RequiredArgsConstructor
@Tag(name = "Quản lý Mẫu Chứng chỉ", description = "APIs cho Danh mục Mẫu Chứng chỉ (Templates)")
// @PreAuthorize("hasRole('ADMIN') or @perm.check('CERTIFICATE_METADATA', T(com.chp.chpers.common.constant.OpEnum).MANAGE)")
public class CertificateTemplateController {

    private final CertificateTemplateService templateService;

    @PostMapping
    @Operation(summary = "Tạo mới một Mẫu chứng chỉ")
    // @PreAuthorize("hasRole('ADMIN') or @perm.check('CERTIFICATE_TEMPLATE', T(com.chp.chpers.common.constant.OpEnum).CREATE)")
    public ResponseEntity<APIResponse<CertificateTemplateDTO.TemplateDetail>> createTemplate(
            @Valid @RequestBody CertificateTemplateDTO.CreateTemplateRequest request) {
        CertificateTemplateDTO.TemplateDetail createdTemplate = templateService.createTemplate(request);
        return CertificateTagController.build(createdTemplate, HttpStatus.CREATED);
    }

    @PutMapping("/{templateId}")
    @Operation(summary = "Cập nhật một Mẫu chứng chỉ")
    // @PreAuthorize("hasRole('ADMIN') or @perm.check('CERTIFICATE_TEMPLATE', T(com.chp.chpers.common.constant.OpEnum).UPDATE)")
    public ResponseEntity<APIResponse<CertificateTemplateDTO.TemplateDetail>> updateTemplate(
            @PathVariable Integer templateId,
            @Valid @RequestBody CertificateTemplateDTO.UpdateTemplateRequest request) {
        CertificateTemplateDTO.TemplateDetail updatedTemplate = templateService.updateTemplate(templateId, request);
        return APIResponse.build(updatedTemplate);
    }

    @DeleteMapping("/{templateId}")
    @Operation(summary = "Xóa (soft delete) một Mẫu chứng chỉ")
    // @PreAuthorize("hasRole('ADMIN') or @perm.check('CERTIFICATE_TEMPLATE', T(com.chp.chpers.common.constant.OpEnum).DELETE)")
    public ResponseEntity<APIResponse<Void>> deleteTemplate(@PathVariable Integer templateId) {
        templateService.deleteTemplate(templateId);
        APIResponse<Void> response = new APIResponse<>();
        response.setSuccess(true);
        response.setMessage("Xóa Mẫu chứng chỉ thành công.");
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{templateId}")
    @Operation(summary = "Lấy chi tiết một Mẫu chứng chỉ (bao gồm các skills liên quan)")
    public ResponseEntity<APIResponse<CertificateTemplateDTO.TemplateDetail>> getTemplateDetail(@PathVariable Integer templateId) {
        CertificateTemplateDTO.TemplateDetail templateDetail = templateService.getTemplateDetail(templateId);
        return APIResponse.build(templateDetail);
    }

    @GetMapping
    @Operation(summary = "Lấy danh sách Mẫu chứng chỉ (phân trang, tìm kiếm)")
    public ResponseEntity<APIResponse<PaginatedResponse<CertificateTemplateDTO.TemplateListItem>>> listTemplates(
            @RequestParam(required = false) String searchTerm,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "name") String sortBy,
            @RequestParam(defaultValue = "asc") String sortDir) {
        PaginatedResponse<CertificateTemplateDTO.TemplateListItem> pageResult =
                templateService.listTemplates(searchTerm, page, size, sortBy, sortDir);
        return APIResponse.build(pageResult);
    }

    @GetMapping("/all")
    @Operation(summary = "Lấy tất cả Mẫu chứng chỉ (cho dropdown)")
    public ResponseEntity<APIResponse<List<CertificateTemplateDTO.TemplateListItem>>> getAllTemplates() {
        List<CertificateTemplateDTO.TemplateListItem> allTemplates = templateService.getAllTemplates();
        return APIResponse.build(allTemplates);
    }

    // API để quản lý skills của template
    @PostMapping("/{templateId}/skills")
    @Operation(summary = "Gán nhiều kỹ năng cho một Mẫu chứng chỉ")
    // @PreAuthorize("hasRole('ADMIN') or @perm.check('CERTIFICATE_TEMPLATE', T(com.chp.chpers.common.constant.OpEnum).UPDATE)")
    public ResponseEntity<APIResponse<Void>> setSkillsForTemplate(
            @PathVariable Integer templateId,
            @RequestBody Set<Integer> skillIds) {
        templateService.setSkillsForTemplate(templateId, skillIds);
        APIResponse<Void> response = new APIResponse<>();
        response.setSuccess(true);
        response.setMessage("Cập nhật danh sách kỹ năng cho Mẫu chứng chỉ thành công.");
        return ResponseEntity.ok(response);
    }

    @PutMapping("/{templateId}/skills/add") // Hoặc POST nếu muốn thêm vào danh sách hiện có
    @Operation(summary = "Thêm các kỹ năng vào một Mẫu chứng chỉ")
    // @PreAuthorize("hasRole('ADMIN') or @perm.check('CERTIFICATE_TEMPLATE', T(com.chp.chpers.common.constant.OpEnum).UPDATE)")
    public ResponseEntity<APIResponse<Void>> addSkillsToTemplate(
            @PathVariable Integer templateId,
            @RequestBody Set<Integer> skillIds) {
        templateService.addSkillsToTemplate(templateId, skillIds);
        APIResponse<Void> response = new APIResponse<>();
        response.setSuccess(true);
        response.setMessage("Thêm kỹ năng vào Mẫu chứng chỉ thành công.");
        return ResponseEntity.ok(response);
    }


    @DeleteMapping("/{templateId}/skills/{skillId}")
    @Operation(summary = "Gỡ một kỹ năng khỏi một Mẫu chứng chỉ")
    // @PreAuthorize("hasRole('ADMIN') or @perm.check('CERTIFICATE_TEMPLATE', T(com.chp.chpers.common.constant.OpEnum).UPDATE)")
    public ResponseEntity<APIResponse<Void>> removeSkillFromTemplate(
            @PathVariable Integer templateId,
            @PathVariable Integer skillId) {
        templateService.removeSkillFromTemplate(templateId, skillId);
        APIResponse<Void> response = new APIResponse<>();
        response.setSuccess(true);
        response.setMessage("Gỡ kỹ năng khỏi Mẫu chứng chỉ thành công.");
        return ResponseEntity.ok(response);
    }
}