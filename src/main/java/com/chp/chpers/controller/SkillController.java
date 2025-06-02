package com.chp.chpers.controller;

import com.chp.chpers.common.dto.APIResponse;
import com.chp.chpers.dto.SkillDTO;
import com.chp.chpers.service.SkillService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/skills")
@RequiredArgsConstructor
@Tag(name = "Quản lý kỹ năng", description = "CRUD và lấy danh sách kỹ năng")
public class SkillController {

    private final SkillService skillService;

    @PostMapping
    @Operation(summary = "Tạo mới kỹ năng")
    public ResponseEntity<APIResponse<Integer>> createSkill(
            @Valid @RequestBody SkillDTO.CreateRequest req) {

        Integer id = skillService.createSkill(req);
        APIResponse<Integer> resp = new APIResponse<>();
        resp.setSuccess(true);
        resp.setMessage("Tạo kỹ năng thành công");
        resp.setData(id);
        return ResponseEntity.ok(resp);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Cập nhật kỹ năng")
    public ResponseEntity<APIResponse<Void>> updateSkill(
            @PathVariable Integer id,
            @Valid @RequestBody SkillDTO.UpdateRequest req) {

        skillService.updateSkill(id, req);
        APIResponse<Void> resp = new APIResponse<>();
        resp.setSuccess(true);
        resp.setMessage("Cập nhật kỹ năng thành công");
        return ResponseEntity.ok(resp);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Xóa kỹ năng")
    public ResponseEntity<APIResponse<Void>> deleteSkill(@PathVariable Integer id) {
        skillService.deleteSkill(id);
        APIResponse<Void> resp = new APIResponse<>();
        resp.setSuccess(true);
        resp.setMessage("Xóa kỹ năng thành công");
        return ResponseEntity.ok(resp);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Chi tiết kỹ năng")
    public ResponseEntity<APIResponse<SkillDTO.Detail>> getSkillDetail(@PathVariable Integer id) {
        SkillDTO.Detail detail = skillService.getSkillDetail(id);
        return APIResponse.build(detail);
    }

    @GetMapping
    @Operation(summary = "Danh sách tất cả kỹ năng")
    public ResponseEntity<APIResponse<SkillDTO.ListResponse>> listSkills() {
        SkillDTO.ListResponse list = skillService.listSkills();
        return APIResponse.build(list);
    }
}
