package com.chp.chpers.controller;

import com.chp.chpers.common.dto.APIResponse;
import com.chp.chpers.dto.UserSkillDTO;
import com.chp.chpers.service.UserSkillService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/users/{userId}/skills")
@RequiredArgsConstructor
@Tag(name = "Quản lý kỹ năng của nhân viên", description = "CRUD UserSkill")
public class UserSkillController {

    private final UserSkillService userSkillService;

    @PostMapping
    @Operation(summary = "Thêm kỹ năng cho user")
    public ResponseEntity<APIResponse<Integer>> addUserSkill(
            @PathVariable Integer userId,
            @Valid @RequestBody UserSkillDTO.CreateRequest req) {

        // Đảm bảo userId path = req.userId()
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

    @PutMapping("/{skillMappingId}")
    @Operation(summary = "Cập nhật proficiency của kỹ năng (userSkill)")
    public ResponseEntity<APIResponse<Void>> updateUserSkill(
            @PathVariable Integer userId,
            @PathVariable Integer skillMappingId,
            @Valid @RequestBody UserSkillDTO.UpdateRequest req) {

        userSkillService.updateUserSkill(skillMappingId, req);
        APIResponse<Void> resp = new APIResponse<>();
        resp.setSuccess(true);
        resp.setMessage("Cập nhật kỹ năng của user thành công");
        return ResponseEntity.ok(resp);
    }

    @DeleteMapping("/{skillMappingId}")
    @Operation(summary = "Xóa (Remove) kỹ năng của user")
    public ResponseEntity<APIResponse<Void>> removeUserSkill(
            @PathVariable Integer userId,
            @PathVariable Integer skillMappingId) {

        userSkillService.removeUserSkill(skillMappingId);
        APIResponse<Void> resp = new APIResponse<>();
        resp.setSuccess(true);
        resp.setMessage("Xóa kỹ năng của user thành công");
        return ResponseEntity.ok(resp);
    }

    @GetMapping("/{skillMappingId}")
    @Operation(summary = "Chi tiết UserSkill")
    public ResponseEntity<APIResponse<UserSkillDTO.Detail>> getUserSkillDetail(
            @PathVariable Integer userId,
            @PathVariable Integer skillMappingId) {

        UserSkillDTO.Detail detail = userSkillService.getUserSkillDetail(skillMappingId);
        return APIResponse.build(detail);
    }

    @GetMapping
    @Operation(summary = "Danh sách tất cả UserSkill của user")
    public ResponseEntity<APIResponse<UserSkillDTO.ListResponse>> listUserSkills(
            @PathVariable Integer userId) {

        UserSkillDTO.ListResponse list = userSkillService.listUserSkillsByUser(userId);
        return APIResponse.build(list);
    }
}
