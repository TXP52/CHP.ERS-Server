package com.chp.chpers.controller;

import com.chp.chpers.common.dto.APIResponse;
import com.chp.chpers.config.security.authz.annotations.resources.RolePermissions; // Ví dụ, nếu bạn có quyền cụ thể cho quản lý danh mục
import com.chp.chpers.dto.CertificateTagDTO;
import com.chp.chpers.model.PaginatedResponse;
import com.chp.chpers.service.CertificateTagService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/certificate-tags")
@RequiredArgsConstructor
@Tag(name = "Quản lý Tag Chứng chỉ", description = "APIs cho Danh mục Tag Chứng chỉ")
// @PreAuthorize("hasRole('ADMIN') or @perm.check('CERTIFICATE_METADATA', T(com.chp.chpers.common.constant.OpEnum).MANAGE)") // Ví dụ quyền chung
public class CertificateTagController {

    private final CertificateTagService certificateTagService;

    @PostMapping
    @Operation(summary = "Tạo mới một Tag chứng chỉ")
    // @PreAuthorize("hasRole('ADMIN') or @perm.check('CERTIFICATE_TAG', T(com.chp.chpers.common.constant.OpEnum).CREATE)")
    public ResponseEntity<APIResponse<CertificateTagDTO.TagDetail>> createTag(
            @Valid @RequestBody CertificateTagDTO.CreateTagRequest request) {
        CertificateTagDTO.TagDetail createdTag = certificateTagService.createTag(request);
        return APIResponse.build(createdTag); // Sử dụng build với HttpStatus
    }

    @PutMapping("/{tagId}")
    @Operation(summary = "Cập nhật một Tag chứng chỉ")
    // @PreAuthorize("hasRole('ADMIN') or @perm.check('CERTIFICATE_TAG', T(com.chp.chpers.common.constant.OpEnum).UPDATE)")
    public ResponseEntity<APIResponse<CertificateTagDTO.TagDetail>> updateTag(
            @PathVariable Integer tagId,
            @Valid @RequestBody CertificateTagDTO.UpdateTagRequest request) {
        CertificateTagDTO.TagDetail updatedTag = certificateTagService.updateTag(tagId, request);
        return APIResponse.build(updatedTag);
    }

    @DeleteMapping("/{tagId}")
    @Operation(summary = "Xóa một Tag chứng chỉ")
    // @PreAuthorize("hasRole('ADMIN') or @perm.check('CERTIFICATE_TAG', T(com.chp.chpers.common.constant.OpEnum).DELETE)")
    public ResponseEntity<APIResponse<Void>> deleteTag(@PathVariable Integer tagId) {
        certificateTagService.deleteTag(tagId);
        APIResponse<Void> response = new APIResponse<>();
        response.setSuccess(true);
        response.setMessage("Xóa Tag chứng chỉ thành công.");
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{tagId}")
    @Operation(summary = "Lấy chi tiết một Tag chứng chỉ")
    public ResponseEntity<APIResponse<CertificateTagDTO.TagDetail>> getTagDetail(@PathVariable Integer tagId) {
        CertificateTagDTO.TagDetail tagDetail = certificateTagService.getTagDetail(tagId);
        return APIResponse.build(tagDetail);
    }

    @GetMapping
    @Operation(summary = "Lấy danh sách Tag chứng chỉ (phân trang)")
    public ResponseEntity<APIResponse<PaginatedResponse<CertificateTagDTO.TagListItem>>> listTags(
            @RequestParam(required = false) String searchTerm,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "name") String sortBy,
            @RequestParam(defaultValue = "asc") String sortDir) {
        PaginatedResponse<CertificateTagDTO.TagListItem> pageResult =
                certificateTagService.listTags(searchTerm, page, size, sortBy, sortDir);
        return APIResponse.build(pageResult);
    }

    @GetMapping("/all")
    @Operation(summary = "Lấy tất cả Tag chứng chỉ (cho dropdown)")
    public ResponseEntity<APIResponse<List<CertificateTagDTO.TagListItem>>> getAllTags() {
        List<CertificateTagDTO.TagListItem> allTags = certificateTagService.getAllTags();
        return APIResponse.build(allTags);
    }
    // Thêm phương thức build trong APIResponse để nhận HttpStatus
    public static <V> ResponseEntity<APIResponse<V>> build(V model, HttpStatus status) {
        APIResponse<V> response = new APIResponse<>();
        response.setSuccess(true);
        response.setData(model);
        return new ResponseEntity<>(response, status);
    }
}