package com.chp.chpers.service;

import com.chp.chpers.dto.authz.AuthzDTO.*;

import java.util.List;

public interface AuthzService {

    /* ===== Permission ===== */
    PermissionDto createPermission(CreatePermissionRequest request);
    PermissionDto updatePermission(UpdatePermissionRequest request);
    void          deletePermission(Integer id);
    PermissionDto getPermission   (Integer id);
    List<PermissionDto> getAllPermissions();

    /* ===== Role ===== */
    RoleDto createRole (CreateRoleRequest request);
    RoleDto updateRole (UpdateRoleRequest request);
    void    deleteRole (Integer id);
    RoleDto getRole    (Integer id);
    List<RoleDto> getAllRoles();
    void addPermissionsToRole(Integer roleId, List<Integer> permissionIds);

    /* ===== User ↔ Role / Permission ===== */
    void assignRole       (AssignRoleRequest request);
    void revokeRole       (RevokeRoleRequest request);
    void assignPermission (AssignPermissionRequest request);
    void revokePermission (RevokePermissionRequest request);

    List<PermissionDto> getUserPermissions(Integer userId);
    List<RoleDto>       getUserRoles      (Integer userId);
}
