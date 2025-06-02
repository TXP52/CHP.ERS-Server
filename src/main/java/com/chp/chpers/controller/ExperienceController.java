package com.chp.chpers.controller;

import com.chp.chpers.common.dto.APIResponse;
import com.chp.chpers.dto.ExperienceDTO;
import com.chp.chpers.model.PaginatedResponse;
import com.chp.chpers.service.ExperienceService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/experiences")
@RequiredArgsConstructor
@Tag(name = "Quản lý kinh nghiệm", description = "CRUD + danh sách phân trang Experience")
public class ExperienceController {

    private final ExperienceService experienceService;

    /*---------- 1. Tạo mới kinh nghiệm (có thể gắn vào UserSkill) ----------*/
    @PostMapping
    @Operation(summary = "Tạo mới kinh nghiệm (có thể gắn vào UserSkill)")
    public ResponseEntity<APIResponse<Integer>> createExperience(
            @Valid @RequestBody ExperienceDTO.CreateExperienceRequest req) {

        Integer id = experienceService.createExperience(req);
        APIResponse<Integer> resp = new APIResponse<>();
        resp.setSuccess(true);
        resp.setMessage("Tạo kinh nghiệm thành công");
        resp.setData(id);
        return ResponseEntity.ok(resp);
    }

    /*---------- 2. Cập nhật kinh nghiệm ----------*/
    @PutMapping("/{id}")
    @Operation(summary = "Cập nhật kinh nghiệm")
    public ResponseEntity<APIResponse<String>> updateExperience(
            @PathVariable Integer id,
            @Valid @RequestBody ExperienceDTO.UpdateExperienceRequest req) {

        experienceService.updateExperience(id, req);
        APIResponse<String> resp = new APIResponse<>();
        resp.setSuccess(true);
        resp.setMessage("Cập nhật kinh nghiệm thành công");
        return ResponseEntity.ok(resp);
    }

    /*---------- 3. Xóa (soft delete) kinh nghiệm ----------*/
    @DeleteMapping("/{id}")
    @Operation(summary = "Xóa (soft delete) kinh nghiệm")
    public ResponseEntity<APIResponse<String>> deleteExperience(@PathVariable Integer id) {
        experienceService.deleteExperience(id);
        APIResponse<String> resp = new APIResponse<>();
        resp.setSuccess(true);
        resp.setMessage("Xóa kinh nghiệm thành công");
        return ResponseEntity.ok(resp);
    }

    /*---------- 4. Chi tiết kinh nghiệm ----------*/
    @GetMapping("/{id}")
    @Operation(summary = "Chi tiết kinh nghiệm")
    public ResponseEntity<APIResponse<ExperienceDTO.ExperienceDetail>> getExperienceDetail(@PathVariable Integer id) {
        ExperienceDTO.ExperienceDetail detail = experienceService.getExperienceDetail(id);
        return APIResponse.build(detail);
    }

    /*---------- 5. Danh sách kinh nghiệm theo UserSkill (phân trang/sort) ----------*/
    @GetMapping("/list/byUserSkill/{userSkillId}")
    @Operation(summary = "Danh sách kinh nghiệm theo UserSkill phân trang/sort")
    public ResponseEntity<APIResponse<PaginatedResponse<ExperienceDTO.ExperienceListItem>>> listExperiencesByUserSkill(
            @PathVariable Integer userSkillId,
            @RequestParam(name = "sortBy", defaultValue = "startDate") String sortBy,
            @RequestParam(name = "sortDir", defaultValue = "desc") String sortDir,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "10") int size
    ) {
        PaginatedResponse<ExperienceDTO.ExperienceListItem> respPage =
                experienceService.listExperiencesByUserSkill(userSkillId, sortBy, sortDir, page, size);
        return APIResponse.build(respPage);
    }

    /*---------- 6. Danh sách kinh nghiệm của user (bất kể skill) (phân trang/sort) ----------*/
    @GetMapping("/list/byUser/{userId}")
    @Operation(summary = "Danh sách kinh nghiệm của user (bất kể skill) phân trang/sort")
    public ResponseEntity<APIResponse<PaginatedResponse<ExperienceDTO.ExperienceListItem>>> listExperiencesByUser(
            @PathVariable Integer userId,
            @RequestParam(name = "sortBy", defaultValue = "startDate") String sortBy,
            @RequestParam(name = "sortDir", defaultValue = "desc") String sortDir,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "10") int size
    ) {
        PaginatedResponse<ExperienceDTO.ExperienceListItem> respPage =
                experienceService.listExperiencesByUser(userId, sortBy, sortDir, page, size);
        return APIResponse.build(respPage);
    }
}
