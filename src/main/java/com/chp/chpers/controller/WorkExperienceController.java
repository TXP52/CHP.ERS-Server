package com.chp.chpers.controller;

import com.chp.chpers.common.dto.APIResponse;
import com.chp.chpers.config.security.authz.annotations.resources.ProfileManagementPermissions; // Import mới
import com.chp.chpers.dto.WorkExperienceDTO;
import com.chp.chpers.model.PaginatedResponse;
import com.chp.chpers.service.WorkExperienceService;
import com.chp.chpers.util.CommonUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/work-experiences")
@RequiredArgsConstructor
@Tag(name = "Hồ sơ năng lực - Kinh nghiệm Làm việc", description = "API quản lý kinh nghiệm làm việc của nhân viên")
public class WorkExperienceController {

    private final WorkExperienceService workExperienceService;

    @PostMapping
    @Operation(summary = "Thêm mới kinh nghiệm làm việc cho nhân viên")
    @ProfileManagementPermissions.CanCreateWorkExperience
    public ResponseEntity<APIResponse<Integer>> addWorkExperience(
            @Valid @RequestBody WorkExperienceDTO.CreateWorkExperienceRequest request) {
        // Ghi chú: Logic kiểm tra quyền sở hữu (user chỉ được thêm kinh nghiệm cho chính mình)
        // nên được xử lý ở tầng service để đảm bảo nghiệp vụ.
        Integer id = workExperienceService.addWorkExperience(request);
        return APIResponse.build(id);
    }

    @PutMapping("/{workExperienceId}")
    @Operation(summary = "Cập nhật thông tin kinh nghiệm làm việc")
    @ProfileManagementPermissions.CanUpdateWorkExperience
    public ResponseEntity<APIResponse<Void>> updateWorkExperience(
            @PathVariable Integer workExperienceId,
            @Valid @RequestBody WorkExperienceDTO.UpdateWorkExperienceRequest request) {
        workExperienceService.updateWorkExperience(workExperienceId, request);
        return APIResponse.build(null, "Cập nhật kinh nghiệm làm việc thành công.");
    }

    @DeleteMapping("/{workExperienceId}")
    @Operation(summary = "Xóa (soft delete) kinh nghiệm làm việc")
    @ProfileManagementPermissions.CanDeleteWorkExperience
    public ResponseEntity<APIResponse<Void>> deleteWorkExperience(@PathVariable Integer workExperienceId) {
        workExperienceService.deleteWorkExperience(workExperienceId);
        return APIResponse.build(null, "Xóa kinh nghiệm làm việc thành công.");
    }

    @GetMapping("/{workExperienceId}")
    @Operation(summary = "Lấy chi tiết kinh nghiệm làm việc")
    @ProfileManagementPermissions.CanReadWorkExperience
    public ResponseEntity<APIResponse<WorkExperienceDTO.WorkExperienceDetail>> getWorkExperienceDetail(
            @PathVariable Integer workExperienceId) {
        WorkExperienceDTO.WorkExperienceDetail detail = workExperienceService.getWorkExperienceDetail(workExperienceId);
        return APIResponse.build(detail);
    }

    @GetMapping("/user/{userId}")
    @Operation(summary = "Lấy danh sách kinh nghiệm làm việc của một nhân viên (phân trang)")
    @ProfileManagementPermissions.CanReadWorkExperience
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