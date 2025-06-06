package com.chp.chpers.controller;

import com.chp.chpers.common.dto.APIResponse;
import com.chp.chpers.dto.CertificateStandardDTO;
import com.chp.chpers.model.PaginatedResponse;
import com.chp.chpers.service.CertificateStandardService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Set;

@RestController
@RequestMapping("/api/v1/certificate-standards")
@RequiredArgsConstructor
@Tag(name = "Quản lý Danh mục Chuẩn Chứng chỉ", description = "APIs cho Danh mục Chuẩn Chứng chỉ (Standards)")
public class CertificateStandardController {

    private final CertificateStandardService standardService;

    @PostMapping
    @Operation(summary = "Tạo mới một Chuẩn chứng chỉ")
    public ResponseEntity<APIResponse<CertificateStandardDTO.StandardDetail>> createStandard(
            @Valid @RequestBody CertificateStandardDTO.CreateStandardRequest request) {
        CertificateStandardDTO.StandardDetail createdStandard = standardService.createStandard(request);
        return APIResponse.build(createdStandard);
    }

    @PutMapping("/{standardId}")
    @Operation(summary = "Cập nhật một Chuẩn chứng chỉ")
    public ResponseEntity<APIResponse<CertificateStandardDTO.StandardDetail>> updateStandard(
            @PathVariable Integer standardId,
            @Valid @RequestBody CertificateStandardDTO.UpdateStandardRequest request) {
        CertificateStandardDTO.StandardDetail updatedStandard = standardService.updateStandard(standardId, request);
        return APIResponse.build(updatedStandard);
    }

    @DeleteMapping("/{standardId}")
    @Operation(summary = "Xóa (soft delete) một Chuẩn chứng chỉ")
    public ResponseEntity<APIResponse<Void>> deleteStandard(@PathVariable Integer standardId) {
        standardService.deleteStandard(standardId);
        APIResponse<Void> response = new APIResponse<>();
        response.setSuccess(true);
        response.setMessage("Xóa Chuẩn chứng chỉ thành công.");
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{standardId}")
    @Operation(summary = "Lấy chi tiết một Chuẩn chứng chỉ (bao gồm các skills liên quan)")
    public ResponseEntity<APIResponse<CertificateStandardDTO.StandardDetail>> getStandardDetail(@PathVariable Integer standardId) {
        CertificateStandardDTO.StandardDetail standardDetail = standardService.getStandardDetail(standardId);
        return APIResponse.build(standardDetail);
    }

    @GetMapping
    @Operation(summary = "Lấy danh sách Chuẩn chứng chỉ (phân trang, tìm kiếm)")
    public ResponseEntity<APIResponse<PaginatedResponse<CertificateStandardDTO.StandardListItem>>> listStandards(
            @RequestParam(required = false) String searchTerm,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "name") String sortBy,
            @RequestParam(defaultValue = "asc") String sortDir) {
        PaginatedResponse<CertificateStandardDTO.StandardListItem> pageResult =
                standardService.listStandards(searchTerm, page, size, sortBy, sortDir);
        return APIResponse.build(pageResult);
    }

    @GetMapping("/all")
    @Operation(summary = "Lấy tất cả Chuẩn chứng chỉ (cho dropdown)")
    public ResponseEntity<APIResponse<List<CertificateStandardDTO.StandardListItem>>> getAllStandards() {
        List<CertificateStandardDTO.StandardListItem> allStandards = standardService.getAllStandards();
        return APIResponse.build(allStandards);
    }

    @PostMapping("/{standardId}/skills")
    @Operation(summary = "Gán danh sách kỹ năng cho một Chuẩn chứng chỉ")
    public ResponseEntity<APIResponse<Void>> setSkillsForStandard(
            @PathVariable Integer standardId,
            @RequestBody Set<Integer> skillIds) {
        standardService.setSkillsForStandard(standardId, skillIds);
        APIResponse<Void> response = new APIResponse<>();
        response.setSuccess(true);
        response.setMessage("Cập nhật danh sách kỹ năng cho Chuẩn chứng chỉ thành công.");
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{standardId}/skills/{skillId}")
    @Operation(summary = "Gỡ một kỹ năng khỏi một Chuẩn chứng chỉ")
    public ResponseEntity<APIResponse<Void>> removeSkillFromStandard(
            @PathVariable Integer standardId,
            @PathVariable Integer skillId) {
        standardService.removeSkillFromStandard(standardId, skillId);
        APIResponse<Void> response = new APIResponse<>();
        response.setSuccess(true);
        response.setMessage("Gỡ kỹ năng khỏi Chuẩn chứng chỉ thành công.");
        return ResponseEntity.ok(response);
    }
}