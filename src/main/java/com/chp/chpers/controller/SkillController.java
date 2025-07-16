package com.chp.chpers.controller;

import com.chp.chpers.common.dto.APIResponse;
import com.chp.chpers.config.security.authz.annotations.resources.ProfileManagementPermissions; // Import mới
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
@Tag(name = "Quản lý Kỹ năng (Danh mục)", description = "APIs cho danh mục kỹ năng chung của hệ thống")
public class SkillController {

    private final SkillService skillService;

    @PostMapping
    @Operation(summary = "Tạo mới một kỹ năng trong danh mục chung")
    @ProfileManagementPermissions.CanCreateSkill
    public ResponseEntity<APIResponse<Integer>> createSkill(
            @Valid @RequestBody SkillDTO.CreateSkillRequest req) {

        Integer createdSkillId = skillService.createSkill(req);
        // Trả về response thành công chứa ID của kỹ năng vừa tạo
        return APIResponse.build(createdSkillId);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Cập nhật thông tin một kỹ năng")
    @ProfileManagementPermissions.CanUpdateSkill
    public ResponseEntity<APIResponse<Void>> updateSkill(
            @PathVariable Integer id,
            @Valid @RequestBody SkillDTO.UpdateSkillRequest req) {

        skillService.updateSkill(id, req);
        // Trả về response thành công không có body dữ liệu
        return APIResponse.build(null);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Xóa (soft delete) một kỹ năng")
    @ProfileManagementPermissions.CanDeleteSkill
    public ResponseEntity<APIResponse<Void>> deleteSkill(@PathVariable Integer id) {
        skillService.deleteSkill(id);
        return APIResponse.build(null);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Lấy thông tin chi tiết của một kỹ năng")
    @ProfileManagementPermissions.CanReadSkill
    public ResponseEntity<APIResponse<SkillDTO.SkillDetail>> getSkillDetail(@PathVariable Integer id) {
        SkillDTO.SkillDetail detail = skillService.getSkillDetail(id);
        return APIResponse.build(detail);
    }

    @GetMapping
    @Operation(summary = "Lấy danh sách kỹ năng (phân trang, sắp xếp, tìm kiếm)")
    @ProfileManagementPermissions.CanReadSkill
    public ResponseEntity<APIResponse<PaginatedResponse<SkillDTO.SkillListItem>>> listSkills(
            @RequestParam(name = "search", required = false) String search,
            @RequestParam(name = "sortBy", defaultValue = "name") String sortBy,
            @RequestParam(name = "sortDir", defaultValue = "asc") String sortDir,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "10") int size
    ) {
        PaginatedResponse<SkillDTO.SkillListItem> responsePage =
                skillService.listSkills(search, sortBy, sortDir, page, size);
        return APIResponse.build(responsePage);
    }
}