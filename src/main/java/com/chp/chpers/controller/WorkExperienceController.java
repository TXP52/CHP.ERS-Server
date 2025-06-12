package com.chp.chpers.controller;

import com.chp.chpers.common.dto.APIResponse; //
import com.chp.chpers.config.security.authz.annotations.resources.UserPermissions; //
import com.chp.chpers.dto.WorkExperienceDTO;
import com.chp.chpers.model.PaginatedResponse; //
import com.chp.chpers.service.WorkExperienceService;
import com.chp.chpers.util.CommonUtils; //
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/work-experiences")
@RequiredArgsConstructor
@Tag(name = "Hồ sơ năng lực - Kinh nghiệm làm việc", description = "API quản lý kinh nghiệm làm việc của nhân viên")
public class WorkExperienceController {

    private final WorkExperienceService workExperienceService;

    @PostMapping
    @Operation(summary = "Thêm mới kinh nghiệm làm việc cho nhân viên")
    // @UserPermissions.CanUpdate // Hoặc một quyền cụ thể hơn cho việc cập nhật hồ sơ cá nhân
    public ResponseEntity<APIResponse<Integer>> addWorkExperience(
            @Valid @RequestBody WorkExperienceDTO.CreateWorkExperienceRequest request) {
        // Nếu userId trong request body cần check với user đang login:
        // Integer currentUserId = CommonUtils.getCurrentUserId();
        // if (!currentUserId.equals(request.userId())) {
        //     throw new APIException(ErrorEnum.ACCESS_DENIED, "Không thể thêm kinh nghiệm cho người dùng khác");
        // }
        Integer id = workExperienceService.addWorkExperience(request);
        return APIResponse.build(id); //
    }

    @PutMapping("/{workExperienceId}")
    @Operation(summary = "Cập nhật thông tin kinh nghiệm làm việc")
    public ResponseEntity<APIResponse<Void>> updateWorkExperience(
            @PathVariable Integer workExperienceId,
            @Valid @RequestBody WorkExperienceDTO.UpdateWorkExperienceRequest request) {
        // Cần kiểm tra xem user hiện tại có quyền cập nhật workExperienceId này không
        workExperienceService.updateWorkExperience(workExperienceId, request);
        APIResponse<Void> response = new APIResponse<>();
        response.setSuccess(true);
        response.setMessage("Cập nhật kinh nghiệm làm việc thành công.");
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{workExperienceId}")
    @Operation(summary = "Xóa (soft delete) kinh nghiệm làm việc")
    public ResponseEntity<APIResponse<Void>> deleteWorkExperience(@PathVariable Integer workExperienceId) {
        // Cần kiểm tra quyền
        workExperienceService.deleteWorkExperience(workExperienceId);
        APIResponse<Void> response = new APIResponse<>();
        response.setSuccess(true);
        response.setMessage("Xóa kinh nghiệm làm việc thành công.");
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{workExperienceId}")
    @Operation(summary = "Lấy chi tiết kinh nghiệm làm việc")
    public ResponseEntity<APIResponse<WorkExperienceDTO.WorkExperienceDetail>> getWorkExperienceDetail(
            @PathVariable Integer workExperienceId) {
        WorkExperienceDTO.WorkExperienceDetail detail = workExperienceService.getWorkExperienceDetail(workExperienceId);
        return APIResponse.build(detail); //
    }

    @GetMapping("/user/{userId}")
    @Operation(summary = "Lấy danh sách kinh nghiệm làm việc của một nhân viên (phân trang)")
    public ResponseEntity<APIResponse<PaginatedResponse<WorkExperienceDTO.WorkExperienceListItem>>> listWorkExperiencesByUser(
            @PathVariable Integer userId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "startDate") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir) {
        // Cần kiểm tra user hiện tại có quyền xem của userId này không, hoặc là chính họ
        PaginatedResponse<WorkExperienceDTO.WorkExperienceListItem> result =
                workExperienceService.listWorkExperiencesByUser(userId, page, size, sortBy, sortDir);
        return APIResponse.build(result); //
    }
}