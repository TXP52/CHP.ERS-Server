package com.chp.chpers.controller;

import com.chp.chpers.common.constant.OpEnum;
import com.chp.chpers.common.dto.APIResponse;
import com.chp.chpers.config.security.authz.annotations.resources.PermissionPermissions;
import com.chp.chpers.config.security.authz.annotations.resources.RolePermissions;
import com.chp.chpers.config.security.authz.annotations.resources.UserPermissions;
import com.chp.chpers.dto.authz.AuthzDTO.*;
import com.chp.chpers.entity.ResourceEntity;
import com.chp.chpers.model.PaginatedResponse;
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
     *  ROLE MANAGEMENT  (resource = "ROLE")
     * ------------------------------------------------------------------ */
    @PostMapping("/roles")
    @Operation(summary = "Tạo vai trò mới")
    @RolePermissions.CanCreate
    public ResponseEntity<APIResponse<RoleDto>> createRole(
            @Valid @RequestBody CreateRoleRequest request) {
        return APIResponse.build(authzService.createRole(request));
    }

    @PutMapping("/roles")
    @Operation(summary = "Cập nhật vai trò")
    @RolePermissions.CanUpdate
    public ResponseEntity<APIResponse<RoleDto>> updateRole(
            @Valid @RequestBody UpdateRoleRequest request) {
        return APIResponse.build(authzService.updateRole(request));
    }

//    @DeleteMapping("/roles/{id}")
//    @Operation(summary = "Xóa vai trò")
//    @RolePermissions.CanDelete
//    public ResponseEntity<APIResponse<Void>> deleteRole(@PathVariable Integer id) {
//        authzService.deleteRole(id);
//        return APIResponse.<Void>build(null);
//    }


    @GetMapping("/roles")
    @Operation(summary = "Danh sách tất cả vai trò")
    @RolePermissions.CanRead
    public ResponseEntity<APIResponse<List<RoleDtoForList>>> getAllRoles() {
        return APIResponse.build(authzService.getAllRoles());
    }

    @PostMapping("/roles/{roleId}/permissions")
    @Operation(summary = "Thêm quyền vào vai trò")
    @RolePermissions.CanAssign
    public ResponseEntity<APIResponse<Void>> addPermissionsToRole(
            @PathVariable Integer roleId,
            @RequestBody List<AssignPermissionRequest> permissionRequests) {

        // Duyệt qua từng permission request và thêm vào role
        for (AssignPermissionRequest request : permissionRequests) {
            authzService.assignPermission(request);
        }
        return APIResponse.<Void>build(null);
    }


    /* ------------------------------------------------------------------
     *  USER ↔ ROLE / PERMISSION ASSIGNMENTS  (resource = "USER")
     * ------------------------------------------------------------------ */
    @PostMapping("/users/roles")
    @Operation(summary = "Gán vai trò cho người dùng")
    @UserPermissions.CanAssignRole
    public ResponseEntity<APIResponse<Void>> assignRole(
            @Valid @RequestBody AssignRoleRequest request) {
        authzService.assignRole(request);
        return APIResponse.<Void>build(null);
    }

    @DeleteMapping("/roles/{roleId}/permissions")
    @Operation(summary = "Gỡ quyền khỏi vai trò")
    @RolePermissions.CanAssign
    public ResponseEntity<APIResponse<Void>> revokePermissionsFromRole(
            @PathVariable Integer roleId,
            @RequestBody List<RevokePermissionRequest> permissionRequests) {

        // Duyệt qua từng permission request và thu hồi từ role
        for (RevokePermissionRequest request : permissionRequests) {
            authzService.revokePermission(request);
        }
        return APIResponse.<Void>build(null);
    }


    @PostMapping("/users/permissions")
    @Operation(summary = "Gán quyền trực tiếp cho người dùng")
    @UserPermissions.CanAssignPermission
    public ResponseEntity<APIResponse<Void>> assignPermissionToUser(
            @Valid @RequestBody AssignPermissionRequest request) {
        authzService.assignPermission(request);
        return APIResponse.<Void>build(null);
    }


    @DeleteMapping("/users/permissions")
    @Operation(summary = "Thu hồi quyền trực tiếp của người dùng")
    @UserPermissions.CanUnassignPermission
    public ResponseEntity<APIResponse<Void>> revokePermissionFromUser(
            @Valid @RequestBody RevokePermissionRequest request) {
        authzService.revokePermission(request);
        return APIResponse.<Void>build(null);
    }


    @GetMapping("/resources")
    @Operation(summary = "Lấy danh sách tất cả tài nguyên (resources)")
    public ResponseEntity<APIResponse<List<ResourceEntity>>> getAllResources() {
        return APIResponse.build(authzService.getAllResources());
    }

    @RolePermissions.CanRead
    @GetMapping("/roles/{roleId}/resources")
    @Operation(summary = "Lấy danh sách resource + permission theo role")
    public ResponseEntity<APIResponse<List<ResourceWithPermDto>>> getResourcesByRole(
            @PathVariable Integer roleId) {

        return APIResponse.build(authzService.getResourcesByRole(roleId));
    }

    @GetMapping("/users/{userId}/resources")
    @Operation(summary = "Lấy danh sách resource, permission và các role của người dùng")
    public ResponseEntity<APIResponse<UserResourceWithRoleDto>> getResourcesByUser(
            @PathVariable Integer userId) {

        return APIResponse.build(authzService.getResourcesByUser(userId));
    }



}