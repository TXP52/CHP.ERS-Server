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
@Tag(name = "Quản lý chứng chỉ", description = "CRUD + danh sách phân trang Certificate")
public class CertificateController {

    private final CertificateService certificateService;

    /*---------- 1. Tạo mới chứng chỉ (có thể gắn vào UserSkill) ----------*/
    @PostMapping
    @Operation(summary = "Tạo mới chứng chỉ (có thể gắn vào UserSkill)")
    public ResponseEntity<APIResponse<Integer>> createCertificate(
            @Valid @RequestBody CertificateDTO.CreateCertificateRequest req) {

        Integer id = certificateService.createCertificate(req);
        APIResponse<Integer> resp = new APIResponse<>();
        resp.setSuccess(true);
        resp.setMessage("Tạo chứng chỉ thành công");
        resp.setData(id);
        return ResponseEntity.ok(resp);
    }

    /*---------- 2. Cập nhật chứng chỉ ----------*/
    @PutMapping("/{id}")
    @Operation(summary = "Cập nhật chứng chỉ")
    public ResponseEntity<APIResponse<String>> updateCertificate(
            @PathVariable Integer id,
            @Valid @RequestBody CertificateDTO.UpdateCertificateRequest req) {

        certificateService.updateCertificate(id, req);
        APIResponse<String> resp = new APIResponse<>();
        resp.setSuccess(true);
        resp.setMessage("Cập nhật chứng chỉ thành công");
        return ResponseEntity.ok(resp);
    }

    /*---------- 3. Xóa (soft delete) chứng chỉ ----------*/
    @DeleteMapping("/{id}")
    @Operation(summary = "Xóa (soft delete) chứng chỉ")
    public ResponseEntity<APIResponse<String>> deleteCertificate(@PathVariable Integer id) {
        certificateService.deleteCertificate(id);
        APIResponse<String> resp = new APIResponse<>();
        resp.setSuccess(true);
        resp.setMessage("Xóa chứng chỉ thành công");
        return ResponseEntity.ok(resp);
    }

    /*---------- 4. Chi tiết chứng chỉ ----------*/
    @GetMapping("/{id}")
    @Operation(summary = "Chi tiết chứng chỉ")
    public ResponseEntity<APIResponse<CertificateDTO.CertificateDetail>> getCertificateDetail(@PathVariable Integer id) {
        CertificateDTO.CertificateDetail detail = certificateService.getCertificateDetail(id);
        return APIResponse.build(detail);
    }

    /*---------- 5. Danh sách chứng chỉ theo UserSkill (phân trang/sort) ----------*/
    @GetMapping("/list/byUserSkill/{userSkillId}")
    @Operation(summary = "Danh sách chứng chỉ theo UserSkill phân trang/sort")
    public ResponseEntity<APIResponse<PaginatedResponse<CertificateDTO.CertificateListItem>>> listCertificatesByUserSkill(
            @PathVariable Integer userSkillId,
            @RequestParam(name = "sortBy", defaultValue = "issueDate") String sortBy,
            @RequestParam(name = "sortDir", defaultValue = "desc") String sortDir,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "10") int size
    ) {
        PaginatedResponse<CertificateDTO.CertificateListItem> respPage =
                certificateService.listCertificatesByUserSkill(userSkillId, sortBy, sortDir, page, size);
        return APIResponse.build(respPage);
    }

    /*---------- 6. Danh sách chứng chỉ của user (bất kể skill) (phân trang/sort) ----------*/
    @GetMapping("/list/byUser/{userId}")
    @Operation(summary = "Danh sách chứng chỉ của user (bất kể skill) phân trang/sort")
    public ResponseEntity<APIResponse<PaginatedResponse<CertificateDTO.CertificateListItem>>> listCertificatesByUser(
            @PathVariable Integer userId,
            @RequestParam(name = "sortBy", defaultValue = "issueDate") String sortBy,
            @RequestParam(name = "sortDir", defaultValue = "desc") String sortDir,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "10") int size
    ) {
        PaginatedResponse<CertificateDTO.CertificateListItem> respPage =
                certificateService.listCertificatesByUser(userId, sortBy, sortDir, page, size);
        return APIResponse.build(respPage);
    }
}
