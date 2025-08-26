package com.chp.chpers.service;

import com.chp.chpers.common.constant.OpEnum;
import com.chp.chpers.dto.AuthzDTO.*;
import com.chp.chpers.entity.ResourceEntity;
import com.chp.chpers.model.PaginatedResponse;

import java.util.List;

public interface AuthzService {

    /* ===== Permission ===== */
    PermissionDto createPermission(CreatePermissionRequest request);
    PermissionDto updatePermission(UpdatePermissionRequest request);
    void          deletePermission(Integer id);
    PermissionDto getPermission   (Integer id);
    PaginatedResponse<PermissionDto> getPermissions(
            int page,
            int size,
            String sortBy,
            String sortDir,
            String resource,
            OpEnum operation,
            String keyword
    );

    /* ===== Role ===== */
    RoleDto createRole (CreateRoleRequest request);
    RoleDto updateRole (UpdateRoleRequest request);
    void    deleteRole (Integer id);
    RoleDto getRole    (Integer id);
    List<RoleDtoForList> getAllRoles();
    List<RoleDtoForList> getAllRoles2();

    void addPermissionsToRole(RolePermissisonRequest request);
    void revokePermissionFromRole (RolePermissisonRequest request);


    /* ===== User ↔ Role / Permission ===== */
    void assignRole       (AssignRoleRequest request);
    void revokeRole       (AssignRoleRequest request);
    void assignPermission (AssignPermissionRequest request);
    void revokePermission (PermissionRequest request);

    List<PermissionDto> getUserPermissions(Integer userId);
    List<RoleDto>       getUserRoles      (Integer userId);

    List<ResourceEntity> getAllResources();

    List<ResourceWithPermDto> getResourcesByRole(Integer roleId);

    ResourceWithPermissionDto getResourcesByUser(Integer userId);

    String getPermissionGuidance(Integer resourceId, OpEnum operation);


    List<RoleDtoForDropdown> getAllRolesForDropdown();




}
