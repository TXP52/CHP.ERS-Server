package com.chp.chpers.controller;

import com.chp.chpers.common.dto.APIResponse;
import com.chp.chpers.config.security.authz.annotations.resources.ProjectPermissions; // Import mới
import com.chp.chpers.dto.ProjectCategoryDTO;
import com.chp.chpers.model.PaginatedResponse;
import com.chp.chpers.service.ProjectCategoryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/project-categories")
@RequiredArgsConstructor
@Tag(name = "Danh mục - Loại Dự án", description = "API quản lý danh mục các loại dự án")
public class ProjectCategoryController {

    private final ProjectCategoryService projectCategoryService;

    @PostMapping
    @Operation(summary = "Tạo mới một loại dự án trong danh mục")
    @ProjectPermissions.CanCreateCategory
    public ResponseEntity<APIResponse<Integer>> createProjectCategory(
            @Valid @RequestBody ProjectCategoryDTO.CreateProjectCategoryRequest request) {
        Integer id = projectCategoryService.createProjectCategory(request);
        return APIResponse.build(id);
    }

    @PutMapping("/{categoryId}")
    @Operation(summary = "Cập nhật thông tin một loại dự án")
    @ProjectPermissions.CanUpdateCategory
    public ResponseEntity<APIResponse<Void>> updateProjectCategory(
            @PathVariable Integer categoryId,
            @Valid @RequestBody ProjectCategoryDTO.UpdateProjectCategoryRequest request) {
        projectCategoryService.updateProjectCategory(categoryId, request);
        return APIResponse.build(null, "Cập nhật loại dự án thành công.");
    }

    @DeleteMapping("/{categoryId}")
    @Operation(summary = "Xóa (soft delete) một loại dự án")
    @ProjectPermissions.CanDeleteCategory
    public ResponseEntity<APIResponse<Void>> deleteProjectCategory(@PathVariable Integer categoryId) {
        projectCategoryService.deleteProjectCategory(categoryId);
        return APIResponse.build(null, "Xóa loại dự án thành công.");
    }

    @GetMapping("/{categoryId}")
    @Operation(summary = "Lấy chi tiết một loại dự án")
    @ProjectPermissions.CanReadCategory
    public ResponseEntity<APIResponse<ProjectCategoryDTO.ProjectCategoryDetail>> getProjectCategoryDetail(
            @PathVariable Integer categoryId) {
        ProjectCategoryDTO.ProjectCategoryDetail detail = projectCategoryService.getProjectCategoryDetail(categoryId);
        return APIResponse.build(detail);
    }

    @GetMapping("/all")
    @Operation(summary = "Lấy danh sách tất cả các loại dự án (không phân trang)")
    @ProjectPermissions.CanReadCategory
    public ResponseEntity<APIResponse<List<ProjectCategoryDTO.ProjectCategoryListItem>>> listAllProjectCategories() {
        List<ProjectCategoryDTO.ProjectCategoryListItem> list = projectCategoryService.listAllProjectCategories();
        return APIResponse.build(list);
    }

    @GetMapping
    @Operation(summary = "Lấy danh sách loại dự án (phân trang, tìm kiếm)")
    @ProjectPermissions.CanReadCategory
    public ResponseEntity<APIResponse<PaginatedResponse<ProjectCategoryDTO.ProjectCategoryListItem>>> listProjectCategories(
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "projectName") String sortBy,
            @RequestParam(defaultValue = "asc") String sortDir) {
        PaginatedResponse<ProjectCategoryDTO.ProjectCategoryListItem> result =
                projectCategoryService.listProjectCategories(search, page, size, sortBy, sortDir);
        return APIResponse.build(result);
    }
}