package com.chp.chpers.controller;

import com.chp.chpers.common.dto.APIResponse;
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
@Tag(name = "Danh mục - Loại công ty", description = "API quản lý các loại công ty (để tham chiếu trong kinh nghiệm làm việc)")
public class CompanyCategoryController {

    private final CompanyCategoryService companyCategoryService;

    @PostMapping
    @Operation(summary = "Tạo mới một loại công ty")
    public ResponseEntity<APIResponse<Integer>> createCompanyCategory(
            @Valid @RequestBody CompanyCategoryDTO.CreateCompanyCategoryRequest request) {
        Integer id = companyCategoryService.createCompanyCategory(request);
        return APIResponse.build(id);
    }

    @PutMapping("/{categoryId}")
    @Operation(summary = "Cập nhật thông tin loại công ty")
    public ResponseEntity<APIResponse<Void>> updateCompanyCategory(
            @PathVariable Integer categoryId,
            @Valid @RequestBody CompanyCategoryDTO.UpdateCompanyCategoryRequest request) {
        companyCategoryService.updateCompanyCategory(categoryId, request);
        APIResponse<Void> response = new APIResponse<>();
        response.setSuccess(true);
        response.setMessage("Cập nhật loại công ty thành công.");
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{categoryId}")
    @Operation(summary = "Xóa (soft delete) loại công ty")
    public ResponseEntity<APIResponse<Void>> deleteCompanyCategory(@PathVariable Integer categoryId) {
        companyCategoryService.deleteCompanyCategory(categoryId);
        APIResponse<Void> response = new APIResponse<>();
        response.setSuccess(true);
        response.setMessage("Xóa loại công ty thành công.");
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{categoryId}")
    @Operation(summary = "Lấy chi tiết loại công ty")
    public ResponseEntity<APIResponse<CompanyCategoryDTO.CompanyCategoryDetail>> getCompanyCategoryDetail(
            @PathVariable Integer categoryId) {
        CompanyCategoryDTO.CompanyCategoryDetail detail = companyCategoryService.getCompanyCategoryDetail(categoryId);
        return APIResponse.build(detail);
    }

    @GetMapping("/all")
    @Operation(summary = "Lấy danh sách tất cả các loại công ty (không phân trang)")
    public ResponseEntity<APIResponse<List<CompanyCategoryDTO.CompanyCategoryListItem>>> listAllCompanyCategories() {
        List<CompanyCategoryDTO.CompanyCategoryListItem> list = companyCategoryService.listAllCompanyCategories();
        return APIResponse.build(list);
    }

    @GetMapping
    @Operation(summary = "Lấy danh sách loại công ty (phân trang, tìm kiếm)")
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