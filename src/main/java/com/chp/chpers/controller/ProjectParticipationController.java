package com.chp.chpers.controller;

import com.chp.chpers.common.constant.ErrorEnum;
import com.chp.chpers.common.dto.APIResponse;
import com.chp.chpers.common.exception.APIException;
import com.chp.chpers.dto.ProjectParticipationDTO;
import com.chp.chpers.model.PaginatedResponse;
import com.chp.chpers.service.ProjectParticipationService;
import com.chp.chpers.util.CommonUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/users/{userId}/project-participations")
@RequiredArgsConstructor
@Tag(name = "Hồ sơ năng lực - Kinh nghiệm Dự án", description = "API quản lý kinh nghiệm dự án của nhân viên")
public class ProjectParticipationController {

    private final ProjectParticipationService projectParticipationService;

    @PostMapping
    @Operation(summary = "Thêm mới một kinh nghiệm dự án cho nhân viên")
    @PreAuthorize("@ownerPerm.checkProfilePermission(#userId, 'PROJECT_PARTICIPATION', T(com.chp.chpers.common.constant.OpEnum).CREATE)")
    public ResponseEntity<APIResponse<Integer>> addProjectParticipation(
            @PathVariable Integer userId,
            @Valid @RequestBody ProjectParticipationDTO.CreateProjectParticipationRequest request) {
        if (!userId.equals(request.userId())) {
            throw new APIException(ErrorEnum.BAD_REQUEST, "User ID trong URL không khớp với User ID trong body request.");
        }
        Integer id = projectParticipationService.addProjectParticipation(request);
        return APIResponse.build(id);
    }

    @PutMapping("/{projectParticipationId}")
    @Operation(summary = "Cập nhật thông tin một kinh nghiệm dự án")
    @PreAuthorize("@ownerPerm.checkProfilePermission(#userId, 'PROJECT_PARTICIPATION', T(com.chp.chpers.common.constant.OpEnum).UPDATE)")
    public ResponseEntity<APIResponse<Void>> updateProjectParticipation(
            @PathVariable Integer userId,
            @PathVariable Integer projectParticipationId,
            @Valid @RequestBody ProjectParticipationDTO.UpdateProjectParticipationRequest request) {
        projectParticipationService.updateProjectParticipation(projectParticipationId, request);
        return APIResponse.build(null, "Cập nhật kinh nghiệm dự án thành công.");
    }

    @DeleteMapping("/{projectParticipationId}")
    @Operation(summary = "Xóa (soft delete) một kinh nghiệm dự án")
    @PreAuthorize("@ownerPerm.checkProfilePermission(#userId, 'PROJECT_PARTICIPATION', T(com.chp.chpers.common.constant.OpEnum).DELETE)")
    public ResponseEntity<APIResponse<Void>> deleteProjectParticipation(
            @PathVariable Integer userId,
            @PathVariable Integer projectParticipationId) {
        projectParticipationService.deleteProjectParticipation(projectParticipationId);
        return APIResponse.build(null, "Xóa kinh nghiệm dự án thành công.");
    }

    @GetMapping("/{projectParticipationId}")
    @Operation(summary = "Lấy chi tiết một kinh nghiệm dự án")
    @PreAuthorize("@ownerPerm.checkProfilePermission(#userId, 'PROJECT_PARTICIPATION', T(com.chp.chpers.common.constant.OpEnum).READ)")
    public ResponseEntity<APIResponse<ProjectParticipationDTO.ProjectParticipationDetail>> getProjectParticipationDetail(
            @PathVariable Integer userId,
            @PathVariable Integer projectParticipationId) {
        ProjectParticipationDTO.ProjectParticipationDetail detail =
                projectParticipationService.getProjectParticipationDetail(projectParticipationId);
        return APIResponse.build(detail);
    }

    @GetMapping
    @Operation(summary = "Lấy danh sách kinh nghiệm dự án của một nhân viên (phân trang)")
    @PreAuthorize("@ownerPerm.checkProfilePermission(#userId, 'PROJECT_PARTICIPATION', T(com.chp.chpers.common.constant.OpEnum).READ)")
    public ResponseEntity<APIResponse<PaginatedResponse<ProjectParticipationDTO.ProjectParticipationListItem>>> listProjectParticipationsByUser(
            @PathVariable Integer userId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "startDate") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir) {
        PaginatedResponse<ProjectParticipationDTO.ProjectParticipationListItem> result =
                projectParticipationService.listProjectParticipationsByUser(userId, page, size, sortBy, sortDir);
        return APIResponse.build(result);
    }

    @GetMapping("/me")
    @Operation(summary = "Lấy danh sách kinh nghiệm dự án của người dùng hiện tại (phân trang, dùng token)")
    public ResponseEntity<APIResponse<PaginatedResponse<ProjectParticipationDTO.ProjectParticipationListItem>>> listMyProjectParticipations(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "startDate") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir) {
        Integer currentUserId = CommonUtils.getCurrentUserId();
        PaginatedResponse<ProjectParticipationDTO.ProjectParticipationListItem> result =
                projectParticipationService.listProjectParticipationsByUser(currentUserId, page, size, sortBy, sortDir);
        return APIResponse.build(result);
    }
}