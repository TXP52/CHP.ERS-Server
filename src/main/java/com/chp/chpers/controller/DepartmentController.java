package com.chp.chpers.controller;

import com.chp.chpers.common.dto.APIResponse;
import com.chp.chpers.dto.DepartmentDTO;
import com.chp.chpers.service.DepartmentService;
import com.fasterxml.jackson.databind.JsonNode;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/departments")
@RequiredArgsConstructor
@Tag(name = "Quản lý phòng ban", description = "API CRUD phòng ban")
public class DepartmentController {

    private final DepartmentService departmentService;

    /*---------- 1. Tạo phòng ban ----------*/
    @PostMapping
    @Operation(summary = "Tạo mới phòng ban")
    public ResponseEntity<APIResponse<Integer>> createDepartment(
            @Valid @RequestBody DepartmentDTO.CreateDepartmentRequest req) {

        Integer id = departmentService.createDepartment(req);
        APIResponse<Integer> resp = new APIResponse<>();
        resp.setSuccess(true);
        resp.setMessage("Tạo phòng ban thành công");
        resp.setData(id);
        return ResponseEntity.ok(resp);
    }

    /*---------- 2. Cập nhật phòng ban ----------*/
    @PutMapping("/{id}")
    @Operation(summary = "Cập nhật phòng ban")
    public ResponseEntity<APIResponse<Void>> updateDepartment(
            @PathVariable Integer id,
            @Valid @RequestBody DepartmentDTO.UpdateDepartmentRequest req) {

        departmentService.updateDepartment(id, req);
        APIResponse<Void> resp = new APIResponse<>();
        resp.setSuccess(true);
        resp.setMessage("Cập nhật phòng ban thành công");
        return ResponseEntity.ok(resp);
    }

    /*---------- 3. Vô hiệu hoá phòng ban ----------*/
    @DeleteMapping("/{id}")
    @Operation(summary = "Vô hiệu hoá phòng ban (soft delete)")
    public ResponseEntity<APIResponse<Void>> disableDepartment(@PathVariable Integer id) {
        departmentService.disableDepartment(id);
        APIResponse<Void> resp = new APIResponse<>();
        resp.setSuccess(true);
        resp.setMessage("Vô hiệu hoá phòng ban thành công");
        return ResponseEntity.ok(resp);
    }

    /*---------- 4. Chi tiết phòng ban ----------*/
    @GetMapping("/{id}")
    @Operation(summary = "Chi tiết phòng ban")
    public ResponseEntity<APIResponse<DepartmentDTO.DepartmentDetail>> getDepartmentDetail(@PathVariable Integer id) {
        DepartmentDTO.DepartmentDetail detail = departmentService.getDepartmentDetail(id);
        return APIResponse.build(detail);
    }

    /*---------- 5. Danh sách phòng ban ----------*/
    @GetMapping
    @Operation(summary = "Danh sách phòng ban chưa xóa")
    public ResponseEntity<APIResponse<DepartmentDTO.DepartmentListResponse>> listDepartments() {
        DepartmentDTO.DepartmentListResponse list = departmentService.listDepartments();
        return APIResponse.build(list);
    }

    @PostMapping("/{departmentId}/users")
    @Operation(summary = "Gán danh sách người dùng vào phòng ban")
    // Example permission, adjust as necessary:
    // @PreAuthorize("@perm.check('DEPARTMENT', T(com.chp.chpers.common.constant.OpEnum).UPDATE)")
    public ResponseEntity<APIResponse<Void>> assignUsersToDepartment(
            @PathVariable Integer departmentId,
            @Valid @RequestBody DepartmentDTO.AssignUserIdsToDepartmentRequest request) {
        departmentService.assignUsersToDepartment(departmentId, request.userIds());
        APIResponse<Void> resp = new APIResponse<>();
        resp.setSuccess(true);
        resp.setMessage("Đã gán " + request.userIds().size() + " người dùng vào phòng ban ID " + departmentId + " thành công.");
        return ResponseEntity.ok(resp);
    }


}
