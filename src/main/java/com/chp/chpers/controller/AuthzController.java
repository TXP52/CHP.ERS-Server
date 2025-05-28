package com.chp.chpers.controller;

import com.chp.chpers.common.dto.APIResponse;
import com.chp.chpers.common.constant.OpEnum;
import com.chp.chpers.config.security.authz.CheckPermission;
import com.chp.chpers.dto.authz.AuthzDTO.*;
import com.chp.chpers.service.AuthzService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("authz")
@RequiredArgsConstructor
@Tag(name = "Quản lý phân quyền", description = "API quản lý quyền, vai trò và phân quyền người dùng")
public class AuthzController {

    private final AuthzService authzService;

    /* ------------------------------------------------------------------
     *  PERMISSION MANAGEMENT  (resource = "PERMISSION")
     * ------------------------------------------------------------------ */
    @PostMapping("/permissions")
    @Operation(summary = "Tạo mới quyền")
    @CheckPermission(resource = "PERMISSION",  op = OpEnum.CREATE)
    public ResponseEntity<APIResponse<PermissionDto>> createPermission(
            @Valid @RequestBody CreatePermissionRequest request) {
        return APIResponse.build(authzService.createPermission(request));
    }

    @PutMapping("/permissions")
    @Operation(summary = "Cập nhật quyền")
    @CheckPermission(resource = "PERMISSION",  op = OpEnum.UPDATE)
    public ResponseEntity<APIResponse<PermissionDto>> updatePermission(
            @Valid @RequestBody UpdatePermissionRequest request) {
        return APIResponse.build(authzService.updatePermission(request));
    }

    @DeleteMapping("/permissions/{id}")
    @Operation(summary = "Xóa quyền")
    @CheckPermission(resource = "PERMISSION",  op = OpEnum.DELETE)
    public ResponseEntity<APIResponse<Void>> deletePermission(@PathVariable Integer id) {
        authzService.deletePermission(id);
        return APIResponse.<Void>build(null);
    }

    @GetMapping("/permissions/{id}")
    @Operation(summary = "Lấy thông tin quyền")
    @CheckPermission(resource = "PERMISSION",  op = OpEnum.READ)
    public ResponseEntity<APIResponse<PermissionDto>> getPermission(@PathVariable Integer id) {
        return APIResponse.build(authzService.getPermission(id));
    }

    @GetMapping("/permissions")
    @Operation(summary = "Danh sách tất cả quyền")
    @CheckPermission(resource = "PERMISSION",  op = OpEnum.READ)
    public ResponseEntity<APIResponse<List<PermissionDto>>> getAllPermissions() {
        return APIResponse.build(authzService.getAllPermissions());
    }

    /* ------------------------------------------------------------------
     *  ROLE MANAGEMENT  (resource = "ROLE")
     * ------------------------------------------------------------------ */
    @PostMapping("/roles")
    @Operation(summary = "Tạo vai trò mới")
    @CheckPermission(resource = "ROLE",        op = OpEnum.CREATE)
    public ResponseEntity<APIResponse<RoleDto>> createRole(
            @Valid @RequestBody CreateRoleRequest request) {
        return APIResponse.build(authzService.createRole(request));
    }

    @PutMapping("/roles")
    @Operation(summary = "Cập nhật vai trò")
    @CheckPermission(resource = "ROLE",        op = OpEnum.UPDATE)
    public ResponseEntity<APIResponse<RoleDto>> updateRole(
            @Valid @RequestBody UpdateRoleRequest request) {
        return APIResponse.build(authzService.updateRole(request));
    }

    @DeleteMapping("/roles/{id}")
    @Operation(summary = "Xóa vai trò")
    @CheckPermission(resource = "ROLE",        op = OpEnum.DELETE)
    public ResponseEntity<APIResponse<Void>> deleteRole(@PathVariable Integer id) {
        authzService.deleteRole(id);
        return APIResponse.<Void>build(null);
    }

    @GetMapping("/roles/{id}")
    @Operation(summary = "Lấy thông tin vai trò")
    @CheckPermission(resource = "ROLE",        op = OpEnum.READ)
    public ResponseEntity<APIResponse<RoleDto>> getRole(@PathVariable Integer id) {
        return APIResponse.build(authzService.getRole(id));
    }

    @GetMapping("/roles")
    @Operation(summary = "Danh sách tất cả vai trò")
    @CheckPermission(resource = "ROLE",        op = OpEnum.READ)
    public ResponseEntity<APIResponse<List<RoleDto>>> getAllRoles() {
        return APIResponse.build(authzService.getAllRoles());
    }

    @PostMapping("/roles/{roleId}/permissions")
    @Operation(summary = "Thêm quyền vào vai trò")
    @CheckPermission(resource = "ROLE",        op = OpEnum.UPDATE)
    public ResponseEntity<APIResponse<Void>> addPermissionsToRole(
            @PathVariable Integer roleId,
            @RequestBody List<Integer> permissionIds) {
        authzService.addPermissionsToRole(roleId, permissionIds);
        return APIResponse.<Void>build(null);
    }

    /* ------------------------------------------------------------------
     *  USER-ROLE / USER-PERMISSION ASSIGNMENT
     * ------------------------------------------------------------------ */
    @PostMapping("/users/roles")
    @Operation(summary = "Gán vai trò cho người dùng")
    @CheckPermission(resource = "USER_ROLE",   op = OpEnum.CREATE)
    public ResponseEntity<APIResponse<Void>> assignRole(
            @Valid @RequestBody AssignRoleRequest request) {
        authzService.assignRole(request);
        return APIResponse.<Void>build(null);
    }

    @DeleteMapping("/users/roles")
    @Operation(summary = "Thu hồi vai trò")
    @CheckPermission(resource = "USER_ROLE",   op = OpEnum.DELETE)
    public ResponseEntity<APIResponse<Void>> revokeRole(
            @Valid @RequestBody RevokeRoleRequest request) {
        authzService.revokeRole(request);
        return APIResponse.<Void>build(null);
    }

    @PostMapping("/users/permissions")
    @Operation(summary = "Gán quyền cho người dùng")
    @CheckPermission(resource = "USER_PERMISSION", op = OpEnum.CREATE)
    public ResponseEntity<APIResponse<Void>> assignPermission(
            @Valid @RequestBody AssignPermissionRequest request) {
        authzService.assignPermission(request);
        return APIResponse.<Void>build(null);
    }

    @DeleteMapping("/users/permissions")
    @Operation(summary = "Thu hồi quyền từ người dùng")
    @CheckPermission(resource = "USER_PERMISSION", op = OpEnum.DELETE)
    public ResponseEntity<APIResponse<Void>> revokePermission(
            @Valid @RequestBody RevokePermissionRequest request) {
        authzService.revokePermission(request);
        return APIResponse.<Void>build(null);
    }

    @GetMapping("/users/{userId}/permissions")
    @Operation(summary = "Quyền của người dùng")
    @CheckPermission(resource = "USER_PERMISSION", op = OpEnum.READ)
    public ResponseEntity<APIResponse<List<PermissionDto>>> getUserPermissions(
            @PathVariable Integer userId) {
        return APIResponse.build(authzService.getUserPermissions(userId));
    }

    @GetMapping("/users/{userId}/roles")
    @Operation(summary = "Vai trò của người dùng")
    @CheckPermission(resource = "USER_ROLE",   op = OpEnum.READ)
    public ResponseEntity<APIResponse<List<RoleDto>>> getUserRoles(
            @PathVariable Integer userId) {
        return APIResponse.build(authzService.getUserRoles(userId));
    }
}
