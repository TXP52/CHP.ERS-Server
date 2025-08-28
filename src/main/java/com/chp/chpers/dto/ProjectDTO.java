// chp-cdc/chp-ers.server/CHP-CDC-CHP-ERS.Server-cbdcd67fd18daed1ffd8a7e9ee476cec13136020/src/main/java/com/chp/chpers/dto/ProjectDTO.java
package com.chp.chpers.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.List;

public class ProjectDTO {
    /*---------- Create Request (bỏ id) ----------*/
    public record CreateProjectRequest(

            @NotBlank(message = "Tên dự án không được để trống")
            @Size(max = 255, message = "Tên dự án không vượt quá 255 ký tự")
            String name,

            @Size(max = 255, message = "Mô tả dự án không vượt quá 255 ký tự")
            String description,

            @NotNull(message = "Giám đốc dự án không được để trống")
            Integer projectManagerId,

            LocalDate startDate,

            LocalDate endDate,

            @NotBlank(message = "Loại dự án không được để trống")
            String type,

            String fundingSource,

            String investorName,

            @NotNull(message = "Bộ phận phụ trách không được để trống")
            Integer departmentsId,

            @NotNull(message = "Công ty phụ trách không được để trống")
            Integer companiesId,

            String linkFolder,

            @NotNull(message = "Ngày dự kiến bắt đầu không được để trống")
            LocalDate estimatedStartDate,

            @NotNull(message = "Ngày dự kiến kết thúc không được để trống")
            LocalDate estimatedEndDate,

            LocalDate warrantyEndDate,
            Integer parentId
    ) {}

    /*---------- Update Request (bỏ id) ----------*/
    public record UpdateProjectRequest(
            @NotBlank(message = "Tên dự án không được để trống")
            String name,

            @NotBlank(message = "Mô tả dự án không được để trống")
            String description,
            LocalDate startDate,
            LocalDate endDate,

            @NotBlank(message = "Loại dự án không được để trống")
            String type,

            String fundingSource,
            String investorName,

            @NotNull(message = "Bộ phận phụ trách không được để trống")
            Integer departmentsId,

            @NotNull(message = "Công ty phụ trách không được để trống")
            Integer companiesId,
            String linkFolder,

            @NotNull(message = "Ngày dự kiến bắt đầu không được để trống")
            LocalDate estimatedStartDate,

            @NotNull(message = "Ngày dự kiến kết thúc không được để trống")
            LocalDate estimatedEndDate,

            LocalDate warrantyEndDate,
            Integer status,
            Integer completionPercentage
    ) {}

    /*---------- Project Hierarchy Item for recursive children ----------*/
    public record ProjectHierarchyItem(
            Integer id,
            String name,
            String code,
            DepartmentDTO.DepartmentListItem departmentName,
            String companyName,
            UsersDTO.UserSearchItemDTO projectManager,
            LocalDate startDate,
            LocalDate endDate,
            Boolean isDeleted,
            Integer parentId,
            String parentName,
            List<ProjectHierarchyItem> childProjects, // Recursive list
            Integer status,
            Integer completionPercentage
    ) {}

    /*---------- Project Detail ----------*/
    public record ProjectDetail(
            Integer id,
            String name,
            String code,
            String description,
            UsersDTO.UserSearchItemDTO projectManager,
            LocalDate startDate,
            LocalDate endDate,
            String type,
            String fundingSource,
            String investorName,
            DepartmentDTO.DepartmentListItem department,
            String companyName,
            String linkFolder,
            LocalDate estimatedStartDate,
            LocalDate estimatedEndDate,
            LocalDate warrantyEndDate,
            List<ProjectHierarchyItem> childProjects,
            Integer status,
            Integer completionPercentage
    ) {}

    /*---------- List Item ----------*/
    public record ProjectListItem(
            Integer id,
            String name,
            String code,
            String projectType,
            DepartmentDTO.DepartmentListItem departmentName,
            String companyName,
            List<UsersDTO.UserSearchItemDTO> projectManagers,
            LocalDate startDate,
            LocalDate endDate,
            Boolean isDeleted,
            Integer parentId,
            String parentName,
            Integer status,
            Integer completionPercentage
    ) {}

    /*---------- List Item for project of current user----------*/
    public record ProjectListOfCurrentUserItem(
            Integer id,
            String name,
            String code,
            String projectType,
            DepartmentDTO.DepartmentListItem departmentName,
            String companyName,
            List<UsersDTO.UserSearchItemDTO> projectManagers,
            LocalDate startDate,
            LocalDate endDate,
            Boolean isDeleted,
            Integer parentId,
            String parentName,
            Long taskCount,
            Long requestCount,
            Integer status,
            Integer completionPercentage
    ) {}

    /*---------- List Response ----------*/
    public record ProjectListResponse(
            List<ProjectDTO.ProjectListItem> projects
    ) {}

    /*---------- List Response for project of current user----------*/
    public record ProjectListOfCurrentUserResponse(
            List<ProjectDTO.ProjectListOfCurrentUserItem> projects
    ) {}

    /*---------- Assign Employee Request ----------*/
    public record AssignEmployeeRequest(
            @NotNull(message = "User ID không được để trống")
            Integer userId,

            @NotBlank(message = "Vai trò không được để trống")
            String role,

            String description
    ) {}

    /*---------- Project Permission DTO ----------*/
    public record ProjectPermissionItem(
            Integer permissionId,
            Integer userId,
            String userName,
            String avatarUrl,
            String role,
            String description
    ) {}

    /*---------- Project Permission List Response ----------*/
    public record ProjectPermissionListResponse(
            List<ProjectPermissionItem> permissions
    ) {}

    /*---------- Project Role DTO for a specific user ----------*/
    public record ProjectRoleDTO(
            Integer userId,
            Integer projectId,
            String role
    ) {}

    /*---------- User Contribution DTO ----------*/
    public record UserContributionDTO(
            Integer userId,
            String username,
            String fullName,
            String avatarUrl,
            long taskCount
    ) {}

    /*---------- Task Status Summary DTO ----------*/
    public record TaskStatusSummaryDTO(
            long totalTasks,
            long assignedTasks,
            long inProgressTasks,
            long completedTasks,
            long onHoldTasks,
            long behindScheduleTasks,
            long overdueTasks
    ) {}

    /*---------- Project Overview DTO ----------*/
    public record ProjectOverviewDTO(
            Integer projectId,
            String projectName,
            String projectCode,
            TaskStatusSummaryDTO taskSummary,
            List<UserContributionDTO> userContributions
    ) {}

    /*---------- User Total Task Count DTO ----------*/
    public record UserTotalTaskCountDTO(
            long totalTaskCount
    ) {}

    public record CreateProjectPayload(
            String name,
            String description,
            Integer projectManagerId,
            UsersDTO.UserSearchItemDTO projectManager,
            LocalDate startDate,
            LocalDate endDate,
            String type,
            String fundingSource,
            String investorName,
            Integer departmentsId,
            String departmentName,
            Integer companiesId,
            String companyName,
            String linkFolder,
            LocalDate estimatedStartDate,
            LocalDate estimatedEndDate,
            LocalDate warrantyEndDate,
            Integer parentId
    ) {}
}