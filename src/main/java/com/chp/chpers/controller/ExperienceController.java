package com.chp.chpers.controller;

import com.chp.chpers.common.dto.APIResponse;
import com.chp.chpers.dto.ExperienceDTO;
import com.chp.chpers.service.ExperienceService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/experiences")
@RequiredArgsConstructor
@Tag(name = "Quản lý kinh nghiệm", description = "CRUD cho Experience")
public class ExperienceController {

    private final ExperienceService experienceService;

    @PostMapping
    @Operation(summary = "Tạo mới kinh nghiệm cho userSkill (nếu có)")
    public ResponseEntity<APIResponse<Integer>> createExperience(
            @Valid @RequestBody ExperienceDTO.CreateRequest req) {

        Integer id = experienceService.createExperience(req);
        APIResponse<Integer> resp = new APIResponse<>();
        resp.setSuccess(true);
        resp.setMessage("Tạo kinh nghiệm thành công");
        resp.setData(id);
        return ResponseEntity.ok(resp);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Cập nhật kinh nghiệm")
    public ResponseEntity<APIResponse<Void>> updateExperience(
            @PathVariable Integer id,
            @Valid @RequestBody ExperienceDTO.UpdateRequest req) {

        experienceService.updateExperience(id, req);
        APIResponse<Void> resp = new APIResponse<>();
        resp.setSuccess(true);
        resp.setMessage("Cập nhật kinh nghiệm thành công");
        return ResponseEntity.ok(resp);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Xóa kinh nghiệm")
    public ResponseEntity<APIResponse<Void>> deleteExperience(@PathVariable Integer id) {
        experienceService.deleteExperience(id);
        APIResponse<Void> resp = new APIResponse<>();
        resp.setSuccess(true);
        resp.setMessage("Xóa kinh nghiệm thành công");
        return ResponseEntity.ok(resp);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Chi tiết kinh nghiệm")
    public ResponseEntity<APIResponse<ExperienceDTO.Detail>> getExperienceDetail(@PathVariable Integer id) {
        ExperienceDTO.Detail detail = experienceService.getExperienceDetail(id);
        return APIResponse.build(detail);
    }

    @GetMapping("/byUserSkill/{userSkillId}")
    @Operation(summary = "Danh sách kinh nghiệm theo userSkill")
    public ResponseEntity<APIResponse<ExperienceDTO.ListResponse>> listExperiencesByUserSkill(
            @PathVariable Integer userSkillId) {

        ExperienceDTO.ListResponse list = experienceService.listExperiencesByUserSkill(userSkillId);
        return APIResponse.build(list);
    }

    @GetMapping("/byUser/{userId}")
    @Operation(summary = "Danh sách kinh nghiệm của user (bất kể skill)")
    public ResponseEntity<APIResponse<ExperienceDTO.ListResponse>> listExperiencesByUser(
            @PathVariable Integer userId) {

        ExperienceDTO.ListResponse list = experienceService.listExperiencesByUser(userId);
        return APIResponse.build(list);
    }
}
