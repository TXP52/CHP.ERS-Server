package com.chp.chpers.controller;

import com.chp.chpers.common.dto.APIResponse;
import com.chp.chpers.dto.CertificateDTO;
import com.chp.chpers.service.CertificateService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/certificates")
@RequiredArgsConstructor
@Tag(name = "Quản lý chứng chỉ/bằng cấp", description = "CRUD cho Certificate")
public class CertificateController {

    private final CertificateService certificateService;

    @PostMapping
    @Operation(summary = "Tạo mới chứng chỉ cho userSkill (nếu có)")
    public ResponseEntity<APIResponse<Integer>> createCertificate(
            @Valid @RequestBody CertificateDTO.CreateRequest req) {

        Integer id = certificateService.createCertificate(req);
        APIResponse<Integer> resp = new APIResponse<>();
        resp.setSuccess(true);
        resp.setMessage("Tạo chứng chỉ thành công");
        resp.setData(id);
        return ResponseEntity.ok(resp);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Cập nhật chứng chỉ")
    public ResponseEntity<APIResponse<Void>> updateCertificate(
            @PathVariable Integer id,
            @Valid @RequestBody CertificateDTO.UpdateRequest req) {

        certificateService.updateCertificate(id, req);
        APIResponse<Void> resp = new APIResponse<>();
        resp.setSuccess(true);
        resp.setMessage("Cập nhật chứng chỉ thành công");
        return ResponseEntity.ok(resp);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Xóa chứng chỉ")
    public ResponseEntity<APIResponse<Void>> deleteCertificate(@PathVariable Integer id) {
        certificateService.deleteCertificate(id);
        APIResponse<Void> resp = new APIResponse<>();
        resp.setSuccess(true);
        resp.setMessage("Xóa chứng chỉ thành công");
        return ResponseEntity.ok(resp);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Chi tiết chứng chỉ")
    public ResponseEntity<APIResponse<CertificateDTO.Detail>> getCertificateDetail(@PathVariable Integer id) {
        CertificateDTO.Detail detail = certificateService.getCertificateDetail(id);
        return APIResponse.build(detail);
    }

    @GetMapping("/byUserSkill/{userSkillId}")
    @Operation(summary = "Danh sách chứng chỉ theo userSkill")
    public ResponseEntity<APIResponse<CertificateDTO.ListResponse>> listCertificatesByUserSkill(
            @PathVariable Integer userSkillId) {

        CertificateDTO.ListResponse list = certificateService.listCertificatesByUserSkill(userSkillId);
        return APIResponse.build(list);
    }

    @GetMapping("/byUser/{userId}")
    @Operation(summary = "Danh sách chứng chỉ của user (bất kể skill)")
    public ResponseEntity<APIResponse<CertificateDTO.ListResponse>> listCertificatesByUser(
            @PathVariable Integer userId) {

        CertificateDTO.ListResponse list = certificateService.listCertificatesByUser(userId);
        return APIResponse.build(list);
    }
}
