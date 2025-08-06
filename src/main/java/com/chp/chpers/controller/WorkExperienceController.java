// File: src/main/java/com/chp/chpers/controller/WorkExperienceController.java
package com.chp.chpers.controller;

import com.chp.chpers.common.dto.APIResponse;
import com.chp.chpers.common.exception.APIException; // Thêm import
import com.chp.chpers.common.constant.ErrorEnum;   // Thêm import
import com.chp.chpers.dto.WorkExperienceDTO;
import com.chp.chpers.model.PaginatedResponse;
import com.chp.chpers.service.WorkExperienceService;
import com.chp.chpers.util.CommonUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/users/{userId}/work-experiences")
@RequiredArgsConstructor
@Tag(name = "Hồ sơ năng lực - Kinh nghiệm Làm việc", description = "API quản lý kinh nghiệm làm việc của nhân viên")
public class WorkExperienceController {

    private final WorkExperienceService workExperienceService;

    @PostMapping
    @Operation(summary = "Thêm mới kinh nghiệm làm việc cho nhân viên")
    @PreAuthorize("@ownerPerm.checkProfilePermission(#userId, 'WORK_EXPERIENCE', T(com.chp.chpers.common.constant.OpEnum).CREATE)")
    public ResponseEntity<APIResponse<Integer>> addWorkExperience(
            @PathVariable Integer userId,
            @Valid @RequestBody WorkExperienceDTO.CreateWorkExperienceRequest request) {

        if (!userId.equals(request.userId())) {
            throw new APIException(ErrorEnum.BAD_REQUEST, "User ID trong URL không khớp với User ID trong body request.");
        }

        Integer id = workExperienceService.addWorkExperience(request);
        return APIResponse.build(id);
    }

    @PutMapping("/{workExperienceId}")
    @Operation(summary = "Cập nhật thông tin kinh nghiệm làm việc")
    @PreAuthorize("@ownerPerm.checkProfilePermission(#userId, 'WORK_EXPERIENCE', T(com.chp.chpers.common.constant.OpEnum).UPDATE)")
    public ResponseEntity<APIResponse<Void>> updateWorkExperience(
            @PathVariable Integer userId,
            @PathVariable Integer workExperienceId,
            @Valid @RequestBody WorkExperienceDTO.UpdateWorkExperienceRequest request) {
        workExperienceService.updateWorkExperience(workExperienceId, request);
        return APIResponse.build(null, "Cập nhật kinh nghiệm làm việc thành công.");
    }

    @DeleteMapping("/{workExperienceId}")
    @Operation(summary = "Xóa (soft delete) kinh nghiệm làm việc")
    @PreAuthorize("@ownerPerm.checkProfilePermission(#userId, 'WORK_EXPERIENCE', T(com.chp.chpers.common.constant.OpEnum).DELETE)")
    public ResponseEntity<APIResponse<Void>> deleteWorkExperience(
            @PathVariable Integer userId,
            @PathVariable Integer workExperienceId) {
        workExperienceService.deleteWorkExperience(workExperienceId);
        return APIResponse.build(null, "Xóa kinh nghiệm làm việc thành công.");
    }

    @GetMapping("/{workExperienceId}")
    @Operation(summary = "Lấy chi tiết kinh nghiệm làm việc")
    @PreAuthorize("@ownerPerm.checkProfilePermission(#userId, 'WORK_EXPERIENCE', T(com.chp.chpers.common.constant.OpEnum).READ)")
    public ResponseEntity<APIResponse<WorkExperienceDTO.WorkExperienceDetail>> getWorkExperienceDetail(
            @PathVariable Integer userId,
            @PathVariable Integer workExperienceId) {
        WorkExperienceDTO.WorkExperienceDetail detail = workExperienceService.getWorkExperienceDetail(workExperienceId);
        return APIResponse.build(detail);
    }

    @GetMapping
    @Operation(summary = "Lấy danh sách kinh nghiệm làm việc của một nhân viên (phân trang)")
    @PreAuthorize("@ownerPerm.checkProfilePermission(#userId, 'WORK_EXPERIENCE', T(com.chp.chpers.common.constant.OpEnum).READ)")
    public ResponseEntity<APIResponse<PaginatedResponse<WorkExperienceDTO.WorkExperienceListItem>>> listWorkExperiencesByUser(
            @PathVariable Integer userId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "startDate") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir) {
        PaginatedResponse<WorkExperienceDTO.WorkExperienceListItem> result =
                workExperienceService.listWorkExperiencesByUser(userId, page, size, sortBy, sortDir);
        return APIResponse.build(result);
    }


    @GetMapping("/me")
    @Operation(summary = "Lấy danh sách kinh nghiệm làm việc của người dùng hiện tại (phân trang, dùng token)")
    public ResponseEntity<APIResponse<PaginatedResponse<WorkExperienceDTO.WorkExperienceListItem>>> listMyWorkExperiences(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "startDate") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir) {
        Integer currentUserId = CommonUtils.getCurrentUserId();
        PaginatedResponse<WorkExperienceDTO.WorkExperienceListItem> result =
                workExperienceService.listWorkExperiencesByUser(currentUserId, page, size, sortBy, sortDir);
        return APIResponse.build(result);
    }
}