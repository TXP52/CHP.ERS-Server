package com.chp.chpers.service.impl;

import com.chp.chpers.common.constant.ErrorEnum;
import com.chp.chpers.common.exception.APIException;
import com.chp.chpers.dto.CompanyDTO;
import com.chp.chpers.dto.DepartmentDTO;
import com.chp.chpers.dto.ProjectDTO;
import com.chp.chpers.dto.UsersDTO;
import com.chp.chpers.entity.*;
import com.chp.chpers.repository.*;
import com.chp.chpers.service.ProjectService;
import com.chp.chpers.util.CommonUtils;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ProjectServiceImpl implements ProjectService {

    private final ProjectRepository projectRepo;
    private final ProjectPermissionRepository projectPermissionRepo;
    private final UserRepository userRepo;

    @Transactional
    @Override
    public Integer createProject(ProjectDTO.CreateProjectRequest dto) {
        UserEntity projectManager = userRepo.findById(dto.projectManagerId())
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND,
                        "Không tìm thấy projectManagerId: " + dto.projectManagerId()));

        ProjectEntity project = new ProjectEntity();
        copyCreateFields(dto, project);
        project.setCreatedAt(LocalDateTime.now());
        project.setCreatedBy(CommonUtils.getCurrentUserName());
        project.setIsDeleted(false);

        projectRepo.save(project);

        // Create ProjectPermissionEntity for the manager
        ProjectPermissionEntity permission = ProjectPermissionEntity.builder()
                .users(projectManager)
                .projects(project)
                .role("Project Manager")
                .isDeleted(false)
                .createdAt(java.time.Instant.now())
                .createdBy(CommonUtils.getCurrentUserName())
                .version(1)
                .build();

        // Assuming you have a ProjectPermissionRepository injected as projectPermissionRepo
        projectPermissionRepo.save(permission);

        return project.getId();
    }

    @Override
    public void updateProject(Integer id, ProjectDTO.UpdateProjectRequest dto) {

    }

    @Transactional
    @Override
    public void disableProject(Integer id) {
        ProjectEntity project = projectRepo.findByIdAndIsDeletedFalse(id);
        if (project == null) {
            throw new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Không tìm thấy dự án id: " + id);
        }
        project.setIsDeleted(true);
        project.setUpdatedAt(LocalDateTime.now());
        project.setUpdatedBy(CommonUtils.getCurrentUserName());
        projectRepo.save(project);

        // Disable all project permissions for this project
        var permissions = projectPermissionRepo.findAll().stream()
                .filter(p -> p.getProjects().getId().equals(id) && !Boolean.TRUE.equals(p.getIsDeleted()))
                .toList();
        for (ProjectPermissionEntity permission : permissions) {
            permission.setIsDeleted(true);
            permission.setUpdatedAt(java.time.Instant.now());
            permission.setUpdatedBy(CommonUtils.getCurrentUserName());
        }
        if (!permissions.isEmpty()) {
            projectPermissionRepo.saveAll(permissions);
        }
    }

    @Override
    public ProjectDTO.ProjectDetail getProjectDetail(Integer id) {
        return null;
    }

    @Override
    public ProjectDTO.ProjectListResponse listProjects() {
        List<ProjectEntity> projects = projectRepo.findByIsDeletedFalse();

        // Sort by name (customize as needed)
        projects.sort(Comparator.comparing(ProjectEntity::getName));

        List<ProjectDTO.ProjectListItem> list = projects.stream().map(project -> {
            // Get department name
            String departmentName = null;
            if (project.getDepartments() != null) {
                departmentName = project.getDepartments().getName();
            }

            // Find the ProjectPermissionEntity with role "Project Manager" for this project
            ProjectPermissionEntity managerPermission = projectPermissionRepo.findAll().stream()
                    .filter(p -> p.getProjects().getId().equals(project.getId())
                            && "Project Manager".equals(p.getRole())
                            && !Boolean.TRUE.equals(p.getIsDeleted()))
                    .findFirst()
                    .orElse(null);

            UserEntity manager = managerPermission != null ? managerPermission.getUsers() : null;

            UsersDTO.UserSearchItemDTO managerDto = null;
            if (manager != null && manager.getUserInfo() != null) {
                String fullName = (manager.getUserInfo().getFirstName() != null ? manager.getUserInfo().getFirstName() : "")
                        + " " + (manager.getUserInfo().getLastName() != null ? manager.getUserInfo().getLastName() : "");
                managerDto = new UsersDTO.UserSearchItemDTO(
                        manager.getId(),
                        manager.getUsername(),
                        fullName.trim(),
                        manager.getAvatarUrl()
                );
            }
            return new ProjectDTO.ProjectListItem(
                    project.getId(),
                    project.getName(),
                    project.getCode(),
                    departmentName,
                    managerDto,
                    project.getStartDate(),
                    project.getEndDate()
            );
        }).collect(Collectors.toList());

        return new ProjectDTO.ProjectListResponse(list);
    }

    /*--------- Helper copy fields ----------*/
    private static void copyCreateFields(ProjectDTO.CreateProjectRequest src, ProjectEntity projectEntity) {
        projectEntity.setCode(src.code());
        projectEntity.setName(src.name());
        projectEntity.setDescription(src.description());
        projectEntity.setStartDate(src.startDate());
        projectEntity.setEndDate(src.endDate());
    }
}
