package com.chp.chpers.service;

import com.chp.chpers.dto.authz.AssignPermissionRequest;
import com.chp.chpers.dto.authz.AssignRoleRequest;
import com.chp.chpers.dto.authz.PermissionRequest;
import com.chp.chpers.dto.authz.RoleRequest;
import com.chp.chpers.entity.PermissionEntity;
import com.chp.chpers.entity.RoleEntity;

import java.util.List;

/**
 * API nghiệp vụ cho quản lý Permission & Role
 * (tạo / sửa / xoá permission, role và ánh xạ tới user).
 */
public interface AuthzService {

    /* ===== PERMISSION ===== */

    /**
     * Tạo mới một Permission.
     */
    PermissionEntity createPerm(PermissionRequest request);

    /**
     * Cập nhật Permission theo id.
     */
    PermissionEntity updatePerm(Integer id, PermissionRequest request);

    /**
     * Xoá Permission.
     */
    void deletePerm(Integer id);

    /* ===== ROLE ===== */

    /**
     * Tạo mới Role.
     */
    RoleEntity createRole(RoleRequest request);

    /**
     * Cập nhật Role theo id.
     */
    RoleEntity updateRole(Integer id, RoleRequest request);

    /**
     * Thêm danh sách Permission vào Role.
     */
    void addPermsToRole(Integer roleId, List<Integer> permissionIds);

    /**
     * Xoá Role.
     */
    void deleteRole(Integer id);

    /* ===== USER MAPPING ===== */

    /**
     * Gán danh sách Role cho User.
     */
    void assignRoles(AssignRoleRequest request);

    /**
     * Gán danh sách Permission trực tiếp cho User.
     */
    void assignPerms(AssignPermissionRequest request);
}
