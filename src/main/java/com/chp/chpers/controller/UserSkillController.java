package com.chp.chpers.controller;

import com.chp.chpers.common.dto.APIResponse;
import com.chp.chpers.dto.UserSkillDTO;
import com.chp.chpers.model.PaginatedResponse;
import com.chp.chpers.service.UserSkillService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/users/{userId}/skills")
@RequiredArgsConstructor
@Tag(name = "Quản lý kỹ năng của nhân viên", description = "CRUD và danh sách phân trang UserSkill")
public class UserSkillController {

    private final UserSkillService userSkillService;

    /*---------- 1. Thêm kỹ năng cho user ----------*/
    @PostMapping
    @Operation(summary = "Thêm kỹ năng cho user")
    public ResponseEntity<APIResponse<Integer>> addUserSkill(
            @PathVariable Integer userId,
            @Valid @RequestBody UserSkillDTO.CreateUSRequest req) {

        // Bảo đảm userId trong path trùng với body
        if (!userId.equals(req.userId())) {
            throw new RuntimeException("Path userId ≠ body.userId");
        }

        Integer id = userSkillService.addUserSkill(userId, req);
        APIResponse<Integer> resp = new APIResponse<>();
        resp.setSuccess(true);
        resp.setMessage("Thêm kỹ năng cho user thành công");
        resp.setData(id);
        return ResponseEntity.ok(resp);
    }

    /*---------- 2. Cập nhật UserSkill ----------*/
    @PutMapping("/{id}")
    @Operation(summary = "Cập nhật UserSkill (isVerified, description)")
    public ResponseEntity<APIResponse<String>> updateUserSkill(
            @PathVariable Integer userId,
            @PathVariable Integer id,
            @Valid @RequestBody UserSkillDTO.UpdateUSRequest req) {

        userSkillService.updateUserSkill(id, req);
        APIResponse<String> resp = new APIResponse<>();
        resp.setSuccess(true);
        resp.setMessage("Cập nhật UserSkill thành công");
        return ResponseEntity.ok(resp);
    }

    /*---------- 3. Xóa (soft delete) UserSkill ----------*/
    @DeleteMapping("/{id}")
    @Operation(summary = "Xóa (soft delete) UserSkill")
    public ResponseEntity<APIResponse<String>> removeUserSkill(
            @PathVariable Integer userId,
            @PathVariable Integer id) {

        userSkillService.removeUserSkill(id);
        APIResponse<String> resp = new APIResponse<>();
        resp.setSuccess(true);
        resp.setMessage("Xóa UserSkill thành công");
        return ResponseEntity.ok(resp);
    }

    /*---------- 4. Chi tiết UserSkill ----------*/
    @GetMapping("/{id}")
    @Operation(summary = "Chi tiết UserSkill")
    public ResponseEntity<APIResponse<UserSkillDTO.USDetail>> getUserSkillDetail(
            @PathVariable Integer userId,
            @PathVariable Integer id) {

        UserSkillDTO.USDetail detail = userSkillService.getUserSkillDetail(id);
        return APIResponse.build(detail);
    }

    /*---------- 5. Danh sách UserSkill của user (phân trang/sort/filter theo skillName) ----------*/
    @GetMapping("/list")
    @Operation(summary = "Danh sách UserSkill của user phân trang/sort/filter theo skillName")
    public ResponseEntity<APIResponse<PaginatedResponse<UserSkillDTO.USListItem>>> listUserSkills(
            @PathVariable Integer userId,
            @RequestParam(name = "search", required = false) String search,
            @RequestParam(name = "sortBy", defaultValue = "skill.name") String sortBy,
            @RequestParam(name = "sortDir", defaultValue = "asc") String sortDir,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "10") int size
    ) {
        PaginatedResponse<UserSkillDTO.USListItem> respPage =
                userSkillService.listUserSkillsByUser(userId, search, sortBy, sortDir, page, size);
        return APIResponse.build(respPage);
    }
}
