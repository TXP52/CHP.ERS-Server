package com.chp.chpers.controller;

import com.chp.chpers.common.constant.ErrorEnum;
import com.chp.chpers.common.dto.APIResponse;
import com.chp.chpers.common.exception.APIException;
import com.chp.chpers.common.util.CommonUtil;
import com.chp.chpers.config.security.authz.annotations.resources.DepartmentPermissions; // Import mới
import com.chp.chpers.dto.DepartmentDTO;
import com.chp.chpers.dto.UsersDTO;
import com.chp.chpers.entity.DepartmentEntity;
import com.chp.chpers.entity.UserEntity;
import com.chp.chpers.repository.DepartmentRepository;
import com.chp.chpers.repository.UserRepository;
import com.chp.chpers.service.DepartmentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/departments")
@RequiredArgsConstructor
@Tag(name = "Quản lý Phòng ban", description = "APIs CRUD cho phòng ban")
public class DepartmentController {

    private final DepartmentService departmentService;
    private final UserRepository userRepo;
    private final DepartmentRepository deptRepo;

    @PostMapping
    @Operation(summary = "Tạo mới phòng ban (Yêu cầu chờ phê duyệt)")
    @DepartmentPermissions.CanCreate
    public ResponseEntity<APIResponse<Integer>> createDepartment(
            @Valid @RequestBody DepartmentDTO.CreateDepartmentRequest req) {

        if (deptRepo.existsByDepartmentCodeAndIsDeletedFalse(req.departmentCode().toUpperCase())) {
            throw new APIException(ErrorEnum.DEPARTMENT_EXIST);
        }

        UserEntity head = userRepo.findById(req.departmentHeadId())
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND,
                        "Không tìm thấy người dùng với ID: " + req.departmentHeadId()));

        var headDto = new UsersDTO.UserSearchItemDTO(
                head.getId(),
                head.getUsername(),
                CommonUtil.generateFullName(head.getUserInfo()),
                head.getAvatarUrl()
        );

        var payload = new DepartmentDTO.CreateDepartmentPayload(
                req.departmentHeadId(),
                req.departmentCode(),
                req.name(),
                req.description(),
                req.establishedDate(),
                headDto
        );

        Integer id = departmentService.createDepartment(payload);

        return APIResponse.build(id, "Tạo phòng ban thành công.");
    }


    @PutMapping("/{id}")
    @Operation(summary = "Cập nhật thông tin phòng ban")
    @DepartmentPermissions.CanUpdate
    public ResponseEntity<APIResponse<Void>> updateDepartment(
            @PathVariable Integer id,
            @Valid @RequestBody DepartmentDTO.UpdateDepartmentRequest req) {

        departmentService.updateDepartment(id, req);
        return APIResponse.build(null, "Cập nhật phòng ban thành công.");
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Vô hiệu hoá phòng ban (soft delete)")
    @DepartmentPermissions.CanDelete
    public ResponseEntity<APIResponse<Void>> disableDepartment(@PathVariable Integer id) {
        departmentService.disableDepartment(id);
        return APIResponse.build(null, "Vô hiệu hoá phòng ban thành công.");
    }

    @GetMapping("/{id}")
    @Operation(summary = "Lấy chi tiết một phòng ban")
    @DepartmentPermissions.CanRead
    public ResponseEntity<APIResponse<DepartmentDTO.DepartmentDetail>> getDepartmentDetail(@PathVariable Integer id) {
        DepartmentDTO.DepartmentDetail detail = departmentService.getDepartmentDetail(id);
        return APIResponse.build(detail);
    }

    @GetMapping
    @Operation(summary = "Lấy danh sách tất cả phòng ban chưa bị xóa")
    @DepartmentPermissions.CanRead
    public ResponseEntity<APIResponse<DepartmentDTO.DepartmentListResponse>> listDepartments() {
        DepartmentDTO.DepartmentListResponse list = departmentService.listDepartments();
        return APIResponse.build(list);
    }

    @PostMapping("/{departmentId}/users")
    @Operation(summary = "Gán danh sách người dùng vào một phòng ban")
    @DepartmentPermissions.CanUpdate // Gán user được xem là hành động "update" phòng ban
    public ResponseEntity<APIResponse<Void>> assignUsersToDepartment(
            @PathVariable Integer departmentId,
            @Valid @RequestBody DepartmentDTO.AssignUserIdsToDepartmentRequest request) {
        departmentService.assignUsersToDepartment(departmentId, request.userIds());
        String message = String.format("Đã gán %d người dùng vào phòng ban ID %d thành công.", request.userIds().size(), departmentId);
        return APIResponse.build(null, message);
    }

    @GetMapping("/{departmentId}/users")
    @Operation(summary = "Lấy danh sách người dùng theo phòng ban")
    @DepartmentPermissions.CanRead
    public ResponseEntity<APIResponse<List<UsersDTO.UserSearchItemDTO>>> getUsersByDepartment(@PathVariable Integer departmentId) {
        List<UsersDTO.UserSearchItemDTO> users = departmentService.getUsersByDepartment(departmentId);
        return APIResponse.build(users);
    }

    @DeleteMapping("/{departmentId}/users")
    @Operation(summary = "Xoá người dùng khỏi phòng ban")
    @DepartmentPermissions.CanUpdate
    public ResponseEntity<APIResponse<Void>> removeUsersFromDepartment(
            @PathVariable Integer departmentId,
            @Valid @RequestBody DepartmentDTO.RemoveUsersFromDepartmentRequest request) {
        departmentService.removeUsersFromDepartment(departmentId, request.userIds());
        String message = String.format("Đã xoá %d người dùng khỏi phòng ban ID %d thành công.", request.userIds().size(), departmentId);
        return APIResponse.build(null, message);
    }
}