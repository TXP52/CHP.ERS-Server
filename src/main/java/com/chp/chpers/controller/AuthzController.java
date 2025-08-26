package com.chp.chpers.controller;

import com.chp.chpers.common.constant.OpEnum;
import com.chp.chpers.common.dto.APIResponse;
import com.chp.chpers.config.security.authz.annotations.resources.PermissionPermissions;
import com.chp.chpers.config.security.authz.annotations.resources.RolePermissions;
import com.chp.chpers.config.security.authz.annotations.resources.UserPermissions;
import com.chp.chpers.dto.AuthzDTO.*;
import com.chp.chpers.entity.ResourceEntity;
import com.chp.chpers.service.AuthzService;
import com.chp.chpers.util.CommonUtils;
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
@Tag(name = "Authorization", description = "API quản lý phân quyền, vai trò và phân quyền người dùng")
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
        RoleDto created = authzService.createRole(request);
        return APIResponse.build(created);
    }

    @GetMapping("/permissions/guidance")
    @Operation(summary = "Lấy hướng dẫn sử dụng cho một quyền cụ thể")
    public ResponseEntity<APIResponse<String>> getPermissionGuidance(
            @RequestParam Integer resourceId,
            @RequestParam OpEnum operation) {

        String guidance = authzService.getPermissionGuidance(resourceId, operation);
        return APIResponse.build(guidance);
    }

    @PutMapping("/roles")
    @Operation(summary = "Cập nhật vai trò")
    @RolePermissions.CanUpdate
    public ResponseEntity<APIResponse<RoleDto>> updateRole(
            @Valid @RequestBody UpdateRoleRequest request) {
        RoleDto updated = authzService.updateRole(request);
        return APIResponse.build(updated);
    }

    @DeleteMapping("/roles/{id}")
    @Operation(summary = "Xóa vai trò")
    @RolePermissions.CanDelete
    public ResponseEntity<APIResponse<String>> deleteRole(@PathVariable Integer id) {
        authzService.deleteRole(id);
        APIResponse<String> resp = new APIResponse<>();
        resp.setSuccess(true);
        resp.setMessage("Xóa vai trò thành công");
        return ResponseEntity.ok(resp);
    }


    @GetMapping("/roles")
    @Operation(summary = "Danh sách tất cả vai trò")
    @RolePermissions.CanRead
    public ResponseEntity<APIResponse<List<RoleDtoForList>>> getAllRoles() {
        List<RoleDtoForList> allRoles = authzService.getAllRoles();
        return APIResponse.build(allRoles);
    }

    @GetMapping("/roles/all")
    @Operation(summary = "Danh sách tất cả vai trò")
    @RolePermissions.CanRead
    public ResponseEntity<APIResponse<List<RoleDtoForList>>> getAllRoles2() {
        List<RoleDtoForList> allRoles = authzService.getAllRoles2();
        return APIResponse.build(allRoles);
    }

    @PostMapping("/roles/permissions")
    @Operation(summary = "Thêm quyền vào vai trò")
    @PermissionPermissions.CanCreate
    public ResponseEntity<APIResponse<String>> addPermissionsToRole(
            @RequestBody List<RolePermissisonRequest> permissionRequests) {

        // Duyệt qua từng permission request và thêm vào role
        for (RolePermissisonRequest request : permissionRequests) {
            authzService.addPermissionsToRole(request);
        }

        APIResponse<String> resp = new APIResponse<>();
        resp.setSuccess(true);
        resp.setMessage("Thêm quyền vào vai trò thành công");
        return ResponseEntity.ok(resp);
    }


    /* ------------------------------------------------------------------
     *  USER ↔ ROLE / PERMISSION ASSIGNMENTS  (resource = "USER")
     * ------------------------------------------------------------------ */

    @PostMapping("/users/roles")
    @Operation(summary = "Gán vai trò cho người dùng")
    @PermissionPermissions.CanUpdate
    public ResponseEntity<APIResponse<String>> assignRole(
            @Valid @RequestBody AssignRoleRequest request) {
        authzService.assignRole(request);

        APIResponse<String> resp = new APIResponse<>();
        resp.setSuccess(true);
        resp.setMessage("Gán vai trò cho người dùng thành công");
        return ResponseEntity.ok(resp);
    }

    @DeleteMapping("/users/roles")
    @Operation(summary = "Gỡ role khỏi người dùng")
    @PermissionPermissions.CanDelete
    public ResponseEntity<APIResponse<String>> removeRole(
            @Valid @RequestBody AssignRoleRequest request) {
        authzService.revokeRole(request);

        APIResponse<String> resp = new APIResponse<>();
        resp.setSuccess(true);
        resp.setMessage("Gỡ vai trò khỏi người dùng thành công");
        return ResponseEntity.ok(resp);
    }


    @DeleteMapping("/roles/permissions")
    @Operation(summary = "Gỡ quyền khỏi vai trò")
    @PermissionPermissions.CanDelete
    public ResponseEntity<APIResponse<String>> revokePermissionsFromRole(
            @RequestBody List<RolePermissisonRequest> permissionRequests) {
        // Duyệt qua từng permission request và thu hồi từ role
        for (RolePermissisonRequest request : permissionRequests) {
            authzService.revokePermissionFromRole(request);
        }

        APIResponse<String> resp = new APIResponse<>();
        resp.setSuccess(true);
        resp.setMessage("Thu hồi quyền khỏi vai trò thành công");
        return ResponseEntity.ok(resp);
    }


    @PostMapping("/users/permissions")
    @Operation(summary = "Gán quyền trực tiếp cho người dùng")
    @PermissionPermissions.CanUpdate
    public ResponseEntity<APIResponse<String>> assignPermissionToUser(
            @Valid @RequestBody AssignPermissionRequest request) {
        authzService.assignPermission(request);

        APIResponse<String> resp = new APIResponse<>();
        resp.setSuccess(true);
        resp.setMessage("Gán quyền trực tiếp cho người dùng thành công");
        return ResponseEntity.ok(resp);
    }


    @DeleteMapping("/users/permissions")
    @Operation(summary = "Thu hồi quyền trực tiếp của người dùng")
    @PermissionPermissions.CanDelete
    public ResponseEntity<APIResponse<String>> revokePermissionFromUser(
            @Valid @RequestBody PermissionRequest request) {
        authzService.revokePermission(request);

        APIResponse<String> resp = new APIResponse<>();
        resp.setSuccess(true);
        resp.setMessage("Thu hồi quyền trực tiếp của người dùng thành công");
        return ResponseEntity.ok(resp);
    }


    @GetMapping("/resources")
    @Operation(summary = "Lấy danh sách tất cả tài nguyên (resources)")
    public ResponseEntity<APIResponse<List<ResourceEntity>>> getAllResources() {
        List<ResourceEntity> list = authzService.getAllResources();
        return APIResponse.build(list);
    }

    @RolePermissions.CanRead
    @GetMapping("/roles/{roleId}/resources")
    @Operation(summary = "Lấy danh sách resource + permission theo role")
    public ResponseEntity<APIResponse<List<ResourceWithPermDto>>> getResourcesByRole(
            @PathVariable Integer roleId) {

        List<ResourceWithPermDto> dtoList = authzService.getResourcesByRole(roleId);
        return APIResponse.build(dtoList);
    }

    @GetMapping("/users/{userId}/resources")
    @Operation(summary = "Lấy danh sách resource, permission và các role của người dùng")
    @UserPermissions.CanRead
    public ResponseEntity<APIResponse<ResourceWithPermissionDto>> getResourcesByUser(
            @PathVariable Integer userId) {

        ResourceWithPermissionDto dto = authzService.getResourcesByUser(userId);
        return APIResponse.build(dto);
    }

    @GetMapping("/users/resources/currentUser")
    @Operation(summary = "Lấy danh sách resource, permission và các role của người dùng")
    public ResponseEntity<APIResponse<ResourceWithPermissionDto>> getResourcesByCurrentUser() {
        Integer userId = CommonUtils.getCurrentUserId();
        ResourceWithPermissionDto dto = authzService.getResourcesByUser(userId);
        return APIResponse.build(dto);
    }

    @GetMapping("/roles/dropdown")
    @Operation(summary = "Lấy danh sách vai trò cho dropdown")
    @RolePermissions.CanRead
    public ResponseEntity<APIResponse<List<RoleDtoForDropdown>>> getAllRolesForDropdown() {
        List<RoleDtoForDropdown> allRoles = authzService.getAllRolesForDropdown();
        return APIResponse.build(allRoles);
    }
}