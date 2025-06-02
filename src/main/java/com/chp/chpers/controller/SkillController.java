package com.chp.chpers.controller;

import com.chp.chpers.common.dto.APIResponse;
import com.chp.chpers.dto.SkillDTO;
import com.chp.chpers.model.PaginatedResponse;
import com.chp.chpers.service.SkillService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/skills")
@RequiredArgsConstructor
@Tag(name = "Quản lý kỹ năng", description = "CRUD và danh sách phân trang/sort/filter cho Skill")
public class SkillController {

    private final SkillService skillService;

    /*---------- 1. Tạo mới kỹ năng ----------*/
    @PostMapping
    @Operation(summary = "Tạo mới kỹ năng")
    public ResponseEntity<APIResponse<Integer>> createSkill(
            @Valid @RequestBody SkillDTO.CreateSkillRequest req) {

        Integer id = skillService.createSkill(req);
        APIResponse<Integer> resp = new APIResponse<>();
        resp.setSuccess(true);
        resp.setMessage("Tạo kỹ năng thành công");
        resp.setData(id);
        return ResponseEntity.ok(resp);
    }

    /*---------- 2. Cập nhật kỹ năng ----------*/
    @PutMapping("/{id}")
    @Operation(summary = "Cập nhật kỹ năng")
    public ResponseEntity<APIResponse<String>> updateSkill(
            @PathVariable Integer id,
            @Valid @RequestBody SkillDTO.UpdateSkillRequest req) {

        skillService.updateSkill(id, req);
        APIResponse<String> resp = new APIResponse<>();
        resp.setSuccess(true);
        resp.setMessage("Cập nhật kỹ năng thành công");
        return ResponseEntity.ok(resp);
    }

    /*---------- 3. Xóa (soft delete) kỹ năng ----------*/
    @DeleteMapping("/{id}")
    @Operation(summary = "Xóa (soft delete) kỹ năng")
    public ResponseEntity<APIResponse<String>> deleteSkill(@PathVariable Integer id) {
        skillService.deleteSkill(id);
        APIResponse<String> resp = new APIResponse<>();
        resp.setSuccess(true);
        resp.setMessage("Xóa kỹ năng thành công");
        return ResponseEntity.ok(resp);
    }

    /*---------- 4. Chi tiết kỹ năng ----------*/
    @GetMapping("/{id}")
    @Operation(summary = "Chi tiết kỹ năng")
    public ResponseEntity<APIResponse<SkillDTO.SkillDetail>> getSkillDetail(@PathVariable Integer id) {
        SkillDTO.SkillDetail detail = skillService.getSkillDetail(id);
        return APIResponse.build(detail);
    }

    /*---------- 5. Danh sách kỹ năng (phân trang/sort/filter theo tên) ----------*/
    @GetMapping("/list")
    @Operation(summary = "Danh sách kỹ năng phân trang/sort/filter theo tên")
    public ResponseEntity<APIResponse<PaginatedResponse<SkillDTO.SkillListItem>>> listSkills(
            @RequestParam(name = "search", required = false) String search,
            @RequestParam(name = "sortBy", defaultValue = "name") String sortBy,
            @RequestParam(name = "sortDir", defaultValue = "asc") String sortDir,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "10") int size
    ) {
        PaginatedResponse<SkillDTO.SkillListItem> respPage =
                skillService.listSkills(search, sortBy, sortDir, page, size);
        return APIResponse.build(respPage);
    }
}
