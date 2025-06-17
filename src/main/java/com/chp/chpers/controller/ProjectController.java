package com.chp.chpers.controller;


import com.chp.chpers.common.dto.APIResponse;
import com.chp.chpers.dto.CompanyDTO;
import com.chp.chpers.dto.DepartmentDTO;
import com.chp.chpers.dto.ProjectDTO;
import com.chp.chpers.service.ProjectService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/projects")
@RequiredArgsConstructor
@Tag(name = "Quản lý dự án", description = "API CRUD cho dự án")
public class ProjectController {

    private final ProjectService projectService;

    /*---------- 1. Tạo dự án ----------*/
    @PostMapping
    @Operation(summary = "Tạo mới dự án")
    public ResponseEntity<APIResponse<Integer>> createProject(
            @Valid @RequestBody ProjectDTO.CreateProjectRequest req) {

        Integer id = projectService.createProject(req);
        APIResponse<Integer> resp = new APIResponse<>();
        resp.setSuccess(true);
        resp.setMessage("Tạo phòng dự án thành công");
        resp.setData(id);
        return ResponseEntity.ok(resp);
    }

    /*---------- 2. Cập nhật dự án ----------*/
    @PutMapping("/{id}")
    @Operation(summary = "Cập nhật dự án")
    public ResponseEntity<APIResponse<Void>> updateProject(
            @PathVariable Integer id,
            @Valid @RequestBody ProjectDTO.UpdateProjectRequest req) {

        projectService.updateProject(id, req);
        APIResponse<Void> resp = new APIResponse<>();
        resp.setSuccess(true);
        resp.setMessage("Cập nhật dự án thành công");
        return ResponseEntity.ok(resp);
    }

    /*---------- 3. Vô hiệu hoá dự án ----------*/
    @DeleteMapping("/{id}")
    @Operation(summary = "Vô hiệu hoá dự án (soft delete)")
    public ResponseEntity<APIResponse<Void>> disableProject(@PathVariable Integer id) {
        projectService.disableProject(id);
        APIResponse<Void> resp = new APIResponse<>();
        resp.setSuccess(true);
        resp.setMessage("Vô hiệu hoá dự án thành công");
        return ResponseEntity.ok(resp);
    }

    /*---------- 5. Danh sách dự án ----------*/
    @GetMapping
    @Operation(summary = "Danh sách dự án chưa xóa")
    public ResponseEntity<APIResponse<ProjectDTO.ProjectListResponse>> listProjects() {
        ProjectDTO.ProjectListResponse list = projectService.listProjects();
        return APIResponse.build(list);
    }
}
