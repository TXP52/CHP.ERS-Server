package com.chp.chpers.service;

import com.chp.chpers.dto.CompanyDTO;
import com.chp.chpers.dto.ProjectDTO;
import com.chp.chpers.model.PaginatedResponse;

import java.util.List;

public interface ProjectService {
    Integer createProject(ProjectDTO.CreateProjectRequest dto);
    void updateProject(Integer id, ProjectDTO.UpdateProjectRequest dto);
    void disableProject(Integer id);
    void restoreProject(Integer id);
    ProjectDTO.ProjectDetail getProjectDetail(Integer id);
    PaginatedResponse<ProjectDTO.ProjectListResponse> getProjectList(
            String searchName,
            String companyName,
            String type,
            String sortBy,
            String sortDir,
            int page,
            int size
    );
    PaginatedResponse<ProjectDTO.ProjectListResponse> getProjectsByDepartment(
            Integer departmentId,
            String searchName,
            String sortBy,
            String sortDir,
            int page,
            int size
    );
    PaginatedResponse<ProjectDTO.ProjectListResponse> getProjectsByCompany(
            Integer companyId,
            String searchName,
            String sortBy,
            String sortDir,
            int page,
            int size
    );
    PaginatedResponse<ProjectDTO.ProjectListOfCurrentUserResponse> getProjectsByCurrentUser(
            String searchName,
            String sortBy,
            String sortDir,
            int page,
            int size
    );
    void assignEmployeeToProject(Integer projectId, ProjectDTO.AssignEmployeeRequest req);
    PaginatedResponse<ProjectDTO.ProjectPermissionListResponse> getProjectPermissionsList(
            Integer projectId,
            String searchName,
            String sortBy,
            String sortDir,
            int page,
            int size
    );
    void removeEmployeeFromProject(Integer projectId, Integer userId);

    ProjectDTO.ProjectRoleDTO getUserRoleInProject(Integer projectId, Integer userId);

    ProjectDTO.ProjectOverviewDTO getProjectOverview(Integer projectId);

    void updateEmployeeRoleInProject(Integer projectId, Integer userId, String roleUpdate);

    ProjectDTO.UserTotalTaskCountDTO countTotalActiveTasksForCurrentUser();
}
