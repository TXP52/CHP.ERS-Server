package com.chp.chpers.dto;

import com.chp.chpers.common.constant.OpEnum;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

public class AuthzDTO {

    /* ---------- Permission DTO ---------- */
    public record PermissionDto(
            String resource,      // Mã tài nguyên (e.g., "USER", "ROLE")
            String operation     // Operation (e.g., "READ", "CREATE")
    ) {}


    public record CreatePermissionRequest(
            @NotBlank(message = "Mã tài nguyên không được trống")
            @Size(max = 50)
            String resourceCode,      // PROJECT / ROLE / …

            @NotNull
            OpEnum operation,         // READ / CREATE …

            @Size(max = 255)
            String description

    ) {}

    public record UpdatePermissionRequest(
            @NotNull Integer id,
            @Size(max = 255) String description
    ) {}

    // Role DTOs
    public record RoleDto(
            Integer id,
            String name,
            String description
    ) {}


    public record RoleDtoForList(
            Integer id,
            String name,
            String description,
            LocalDateTime createdAt,
            String createdBy,
            Boolean isDeleted
    ) {}

    public record CreateRoleRequest(
            @NotBlank(message = "Tên vai trò không được để trống")
            @Size(max = 50, message = "Tên vai trò không quá 50 ký tự")
            String name,

            @Size(max = 255, message = "Mô tả không quá 255 ký tự")
            String description

    ) {}

    public record UpdateRoleRequest(
            @NotNull(message = "ID vai trò không được để trống")
            Integer id,

            @NotBlank(message = "Tên vai trò không được để trống")
            @Size(max = 50, message = "Tên vai trò không quá 50 ký tự")
            String name,

            @Size(max = 255, message = "Mô tả không quá 255 ký tự")
            String description


    ) {}

    // User Authorization DTOs
    public record AssignRoleRequest(
            @NotNull(message = "ID người dùng không được để trống")
            Integer userId,

            @NotNull(message = "ID vai trò không được để trống")
            Integer roleId
    ) {}

    public record RevokeRoleRequest(
            @NotNull(message = "ID người dùng không được để trống")
            Integer userId,

            @NotNull(message = "ID vai trò không được để trống")
            Integer roleId
    ) {}


    public record ResourceWithPermDto(
            Integer id,
            String code,
            String description,
            Set<PermissionDto> permissions
    ) {}

    public record ResourceWithPermDto2(
            Integer id,
            String code,
            String description,
            Set<PermissionForUserDto> permissions
    ) {}

    public record RoleWithResourceDto(
            Integer roleId,                           // ID vai trò
            String roleName,                          // Tên vai trò
            List<ResourceWithPermDto> resources       // Resources với permissions của vai trò
    ) {}

    public record ResourceWithPermissionDto(
            Integer userId,                          // ID người dùng
            String username,                         // Tên người dùng
            Set<RoleWithResourceDto> roles,           // Các vai trò của người dùng, mỗi vai trò chứa permissions và resources
            Set<ResourceWithPermDto2> permissions          // Các quyền trực tiếp của người dùng (nếu có)

    ) {}

    public record PermissionForUserDto(
            String resource,      // Mã tài nguyên (e.g., "USER", "ROLE")
            String resourceDescription, // Mô tả tài nguyên
            String operation,     // Operation (e.g., "READ", "CREATE")
            Long expirationDate, // Ngày hết hạn quyền, có thể null nếu không có hạn chế
            String createdBy, // Người tạo quyền
            Long createdAt // Ngày tạo quyền

    ) {}

    public record AssignPermissionRequest(
            @NotNull(message = "ID người dùng không được để trống")
            Integer userId,

            @NotNull(message = "ID tài nguyên không được để trống")
            Integer resourceId,

            @NotNull(message = "Operation không được để trống")
            OpEnum operation,

            LocalDateTime expirationDate // Ngày hết hạn quyền, có thể null nếu không có hạn chế
    ) {}

    public record PermissionRequest(
            @NotNull(message = "ID người dùng không được để trống")
            Integer userId,

            @NotNull(message = "ID tài nguyên không được để trống")
            Integer resourceId,

            @NotNull(message = "Operation không được để trống")
            OpEnum operation
    ) {}


    public record RolePermissisonRequest(
            @NotNull(message = "ID vai trò không được để trống")
            Integer roleId,

            @NotNull(message = "ID tài nguyên không được để trống")
            Integer resourceId,

            @NotNull(message = "Operation không được để trống")
            OpEnum operation
    ) {}

    public record RevokePermissionRequest(
            @NotNull(message = "ID người dùng không được để trống")
            Integer userId,

            @NotBlank(message = "Mã tài nguyên không được để trống")
            String resourceCode,

            @NotNull(message = "Operation không được để trống")
            OpEnum operation
    ) {}

    public record RoleDtoForDropdown(
            Integer id,
            String name
    ) {}



}