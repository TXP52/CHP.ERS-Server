package com.chp.chpers.controller;

import com.chp.chpers.common.dto.APIResponse;
import com.chp.chpers.dto.UserSkillDTO;
import com.chp.chpers.model.PaginatedResponse;
import com.chp.chpers.service.UserSkillService;
import com.chp.chpers.util.CommonUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/users/{userId}/skills")
@RequiredArgsConstructor
@Tag(name = "Quản lý Kỹ năng của Nhân viên", description = "APIs CRUD và danh sách kỹ năng cho từng nhân viên")
public class UserSkillController {

    private final UserSkillService userSkillService;

    @PostMapping
    @Operation(summary = "Thêm một kỹ năng cho nhân viên")
    @PreAuthorize("@ownerPerm.checkProfilePermission(#userId, 'USER_SKILL', T(com.chp.chpers.common.constant.OpEnum).CREATE)")
    public ResponseEntity<APIResponse<Integer>> addUserSkill(
            @PathVariable Integer userId,
            @Valid @RequestBody UserSkillDTO.CreateUSRequest req) {
        Integer userSkillId = userSkillService.addUserSkill(userId, req);
        return APIResponse.build(userSkillId);
    }

    @PutMapping("/{userSkillId}")
    @Operation(summary = "Cập nhật một kỹ năng của nhân viên (ví dụ: xác thực, mô tả)")
    @PreAuthorize("@ownerPerm.checkProfilePermission(#userId, 'USER_SKILL', T(com.chp.chpers.common.constant.OpEnum).UPDATE)")
    public ResponseEntity<APIResponse<Void>> updateUserSkill(
            @PathVariable Integer userId,
            @PathVariable("userSkillId") Integer id,
            @Valid @RequestBody UserSkillDTO.UpdateUSRequest req) {
        userSkillService.updateUserSkill(id, req);
        return APIResponse.build(null);
    }

    @DeleteMapping("/{userSkillId}")
    @Operation(summary = "Xóa (soft delete) một kỹ năng khỏi nhân viên")
    @PreAuthorize("@ownerPerm.checkProfilePermission(#userId, 'USER_SKILL', T(com.chp.chpers.common.constant.OpEnum).DELETE)")
    public ResponseEntity<APIResponse<Void>> removeUserSkill(
            @PathVariable Integer userId,
            @PathVariable("userSkillId") Integer id) {
        userSkillService.removeUserSkill(id);
        return APIResponse.build(null);
    }

    @GetMapping("/{userSkillId}")
    @Operation(summary = "Lấy chi tiết một kỹ năng của nhân viên")
    @PreAuthorize("@ownerPerm.checkProfilePermission(#userId, 'USER_SKILL', T(com.chp.chpers.common.constant.OpEnum).READ)")
    public ResponseEntity<APIResponse<UserSkillDTO.USDetail>> getUserSkillDetail(
            @PathVariable Integer userId,
            @PathVariable("userSkillId") Integer id) {
        UserSkillDTO.USDetail detail = userSkillService.getUserSkillDetail(id);
        return APIResponse.build(detail);
    }

    @GetMapping
    @Operation(summary = "Lấy danh sách kỹ năng của nhân viên (phân trang, sắp xếp, tìm kiếm)")
    @PreAuthorize("@ownerPerm.checkProfilePermission(#userId, 'USER_SKILL', T(com.chp.chpers.common.constant.OpEnum).READ)")
    public ResponseEntity<APIResponse<PaginatedResponse<UserSkillDTO.USListItem>>> listUserSkills(
            @PathVariable Integer userId,
            @RequestParam(name = "search", required = false) String search,
            @RequestParam(name = "sortBy", defaultValue = "skill.name") String sortBy,
            @RequestParam(name = "sortDir", defaultValue = "asc") String sortDir,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "10") int size
    ) {
        PaginatedResponse<UserSkillDTO.USListItem> responsePage =
                userSkillService.listUserSkillsByUser(userId, search, sortBy, sortDir, page, size);
        return APIResponse.build(responsePage);
    }

//    @GetMapping("/me/skills")
//    @Operation(summary = "Lấy danh sách kỹ năng của người dùng hiện tại (phân trang, tìm kiếm, dùng token)")
//    public ResponseEntity<APIResponse<PaginatedResponse<UserSkillDTO.USListItem>>> listMySkills(
//            @RequestParam(name = "search", required = false) String search,
//            @RequestParam(name = "sortBy", defaultValue = "skill.name") String sortBy,
//            @RequestParam(name = "sortDir", defaultValue = "asc") String sortDir,
//            @RequestParam(name = "page", defaultValue = "0") int page,
//            @RequestParam(name = "size", defaultValue = "10") int size
//    ) {
//        Integer currentUserId = CommonUtils.getCurrentUserId();
//        PaginatedResponse<UserSkillDTO.USListItem> responsePage =
//                userSkillService.listUserSkillsByUser(currentUserId, search, sortBy, sortDir, page, size);
//        return APIResponse.build(responsePage);
//    }

}