package com.chp.chpers.controller;

import com.chp.chpers.common.dto.APIResponse;
import com.chp.chpers.dto.PastProjectDTO;
import com.chp.chpers.model.PaginatedResponse;
import com.chp.chpers.service.PastProjectService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/projects")
@RequiredArgsConstructor
@Tag(name = "Quản lý dự án cũ", description = "CRUD + danh sách dự án nhân viên đã tham gia")
public class PastProjectController {

    private final PastProjectService projectService;

    @PostMapping
    @Operation(summary = "Tạo mới dự án")
    public ResponseEntity<APIResponse<Integer>> createProject(
            @Valid @RequestBody PastProjectDTO.CreateProjectRequest req) {

        Integer id = projectService.createProject(req);
        APIResponse<Integer> resp = new APIResponse<>();
        resp.setSuccess(true);
        resp.setMessage("Tạo dự án thành công");
        resp.setData(id);
        return ResponseEntity.ok(resp);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Cập nhật dự án")
    public ResponseEntity<APIResponse<String>> updateProject(
            @PathVariable Integer id,
            @Valid @RequestBody PastProjectDTO.UpdateProjectRequest req) {

        projectService.updateProject(id, req);
        APIResponse<String> resp = new APIResponse<>();
        resp.setSuccess(true);
        resp.setMessage("Cập nhật dự án thành công");
        return ResponseEntity.ok(resp);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Xóa (soft delete) dự án")
    public ResponseEntity<APIResponse<String>> deleteProject(@PathVariable Integer id) {
        projectService.deleteProject(id);
        APIResponse<String> resp = new APIResponse<>();
        resp.setSuccess(true);
        resp.setMessage("Xóa dự án thành công");
        return ResponseEntity.ok(resp);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Chi tiết dự án")
    public ResponseEntity<APIResponse<PastProjectDTO.ProjectDetail>> getProjectDetail(@PathVariable Integer id) {
        PastProjectDTO.ProjectDetail detail = projectService.getProjectDetail(id);
        return APIResponse.build(detail);
    }

    @GetMapping("/list/byUser/{userId}")
    @Operation(summary = "Danh sách dự án của user (phân trang/sort)")
    public ResponseEntity<APIResponse<PaginatedResponse<PastProjectDTO.ProjectListItem>>> listProjectsByUser(
            @PathVariable Integer userId,
            @RequestParam(name = "sortBy", defaultValue = "startDate") String sortBy,
            @RequestParam(name = "sortDir", defaultValue = "desc") String sortDir,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "10") int size
    ) {
        PaginatedResponse<PastProjectDTO.ProjectListItem> respPage =
                projectService.listProjectsByUser(userId, sortBy, sortDir, page, size);
        return APIResponse.build(respPage);
    }
}
