package com.chp.chpers.controller;

import com.chp.chpers.common.dto.APIResponse; //
import com.chp.chpers.dto.ProjectParticipationDTO;
import com.chp.chpers.model.PaginatedResponse; //
import com.chp.chpers.service.ProjectParticipationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/project-participations")
@RequiredArgsConstructor
@Tag(name = "Hồ sơ năng lực - Kinh nghiệm dự án", description = "API quản lý kinh nghiệm dự án của nhân viên")
public class ProjectParticipationController {

    private final ProjectParticipationService projectParticipationService;

    @PostMapping
    @Operation(summary = "Thêm mới kinh nghiệm dự án cho nhân viên")
    public ResponseEntity<APIResponse<Integer>> addProjectParticipation(
            @Valid @RequestBody ProjectParticipationDTO.CreateProjectParticipationRequest request) {
        Integer id = projectParticipationService.addProjectParticipation(request);
        return APIResponse.build(id); //
    }

    @PutMapping("/{projectParticipationId}")
    @Operation(summary = "Cập nhật thông tin kinh nghiệm dự án")
    public ResponseEntity<APIResponse<Void>> updateProjectParticipation(
            @PathVariable Integer projectParticipationId,
            @Valid @RequestBody ProjectParticipationDTO.UpdateProjectParticipationRequest request) {
        projectParticipationService.updateProjectParticipation(projectParticipationId, request);
        APIResponse<Void> response = new APIResponse<>();
        response.setSuccess(true);
        response.setMessage("Cập nhật kinh nghiệm dự án thành công.");
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{projectParticipationId}")
    @Operation(summary = "Xóa (soft delete) kinh nghiệm dự án")
    public ResponseEntity<APIResponse<Void>> deleteProjectParticipation(@PathVariable Integer projectParticipationId) {
        projectParticipationService.deleteProjectParticipation(projectParticipationId);
        APIResponse<Void> response = new APIResponse<>();
        response.setSuccess(true);
        response.setMessage("Xóa kinh nghiệm dự án thành công.");
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{projectParticipationId}")
    @Operation(summary = "Lấy chi tiết kinh nghiệm dự án")
    public ResponseEntity<APIResponse<ProjectParticipationDTO.ProjectParticipationDetail>> getProjectParticipationDetail(
            @PathVariable Integer projectParticipationId) {
        ProjectParticipationDTO.ProjectParticipationDetail detail =
                projectParticipationService.getProjectParticipationDetail(projectParticipationId);
        return APIResponse.build(detail); //
    }

    @GetMapping("/user/{userId}")
    @Operation(summary = "Lấy danh sách kinh nghiệm dự án của một nhân viên (phân trang)")
    public ResponseEntity<APIResponse<PaginatedResponse<ProjectParticipationDTO.ProjectParticipationListItem>>> listProjectParticipationsByUser(
            @PathVariable Integer userId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "startDate") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir) {
        PaginatedResponse<ProjectParticipationDTO.ProjectParticipationListItem> result =
                projectParticipationService.listProjectParticipationsByUser(userId, page, size, sortBy, sortDir);
        return APIResponse.build(result); //
    }
}