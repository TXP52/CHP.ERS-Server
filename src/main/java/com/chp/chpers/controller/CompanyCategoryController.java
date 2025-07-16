package com.chp.chpers.controller;

import com.chp.chpers.common.dto.APIResponse;
import com.chp.chpers.config.security.authz.annotations.resources.CompanyPermissions; // Import mới
import com.chp.chpers.dto.CompanyCategoryDTO;
import com.chp.chpers.model.PaginatedResponse;
import com.chp.chpers.service.CompanyCategoryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/company-categories")
@RequiredArgsConstructor
@Tag(name = "Danh mục - Công ty", description = "API quản lý danh mục các công ty (đối tác, khách hàng...)")
public class CompanyCategoryController {

    private final CompanyCategoryService companyCategoryService;

    @PostMapping
    @Operation(summary = "Tạo mới một công ty trong danh mục")
    @CompanyPermissions.CanCreateCategory
    public ResponseEntity<APIResponse<Integer>> createCompanyCategory(
            @Valid @RequestBody CompanyCategoryDTO.CreateCompanyCategoryRequest request) {
        Integer id = companyCategoryService.createCompanyCategory(request);
        return APIResponse.build(id);
    }

    @PutMapping("/{categoryId}")
    @Operation(summary = "Cập nhật thông tin một công ty trong danh mục")
    @CompanyPermissions.CanUpdateCategory
    public ResponseEntity<APIResponse<Void>> updateCompanyCategory(
            @PathVariable Integer categoryId,
            @Valid @RequestBody CompanyCategoryDTO.UpdateCompanyCategoryRequest request) {
        companyCategoryService.updateCompanyCategory(categoryId, request);
        return APIResponse.build(null, "Cập nhật loại công ty thành công.");
    }

    @DeleteMapping("/{categoryId}")
    @Operation(summary = "Xóa (soft delete) một công ty khỏi danh mục")
    @CompanyPermissions.CanDeleteCategory
    public ResponseEntity<APIResponse<Void>> deleteCompanyCategory(@PathVariable Integer categoryId) {
        companyCategoryService.deleteCompanyCategory(categoryId);
        return APIResponse.build(null, "Xóa loại công ty thành công.");
    }

    @GetMapping("/{categoryId}")
    @Operation(summary = "Lấy chi tiết một công ty trong danh mục")
    @CompanyPermissions.CanReadCategory
    public ResponseEntity<APIResponse<CompanyCategoryDTO.CompanyCategoryDetail>> getCompanyCategoryDetail(
            @PathVariable Integer categoryId) {
        CompanyCategoryDTO.CompanyCategoryDetail detail = companyCategoryService.getCompanyCategoryDetail(categoryId);
        return APIResponse.build(detail);
    }

    @GetMapping("/all")
    @Operation(summary = "Lấy danh sách tất cả công ty trong danh mục (không phân trang)")
    @CompanyPermissions.CanReadCategory
    public ResponseEntity<APIResponse<List<CompanyCategoryDTO.CompanyCategoryListItem>>> listAllCompanyCategories() {
        List<CompanyCategoryDTO.CompanyCategoryListItem> list = companyCategoryService.listAllCompanyCategories();
        return APIResponse.build(list);
    }

    @GetMapping
    @Operation(summary = "Lấy danh sách công ty trong danh mục (phân trang, tìm kiếm)")
    @CompanyPermissions.CanReadCategory
    public ResponseEntity<APIResponse<PaginatedResponse<CompanyCategoryDTO.CompanyCategoryListItem>>> listCompanyCategories(
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "companyName") String sortBy,
            @RequestParam(defaultValue = "asc") String sortDir) {
        PaginatedResponse<CompanyCategoryDTO.CompanyCategoryListItem> result =
                companyCategoryService.listCompanyCategories(search, page, size, sortBy, sortDir);
        return APIResponse.build(result);
    }
}