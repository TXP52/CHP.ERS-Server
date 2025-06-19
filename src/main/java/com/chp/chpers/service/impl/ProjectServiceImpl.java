package com.chp.chpers.service.impl;

import com.chp.chpers.common.constant.ErrorEnum;
import com.chp.chpers.common.exception.APIException;
import com.chp.chpers.common.util.CommonUtil;
import com.chp.chpers.dto.CompanyDTO;
import com.chp.chpers.dto.DepartmentDTO;
import com.chp.chpers.dto.ProjectDTO;
import com.chp.chpers.dto.UsersDTO;
import com.chp.chpers.entity.*;
import com.chp.chpers.model.PaginatedResponse;
import com.chp.chpers.repository.*;
import com.chp.chpers.service.ProjectService;
import com.chp.chpers.util.CommonUtils;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ProjectServiceImpl implements ProjectService {

    private final ProjectRepository projectRepo;
    private final ProjectPermissionRepository projectPermissionRepo;
    private final UserRepository userRepo;
    private final DepartmentRepository departmentRepo;
    private final CompanyRepository companyRepo;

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
        ProjectEntity savedProject = projectRepo.save(project);

        //Create default project permission for project manager
        ProjectPermissionEntity permission = new ProjectPermissionEntity();
        permission.setProjects(savedProject);
        permission.setUsers(projectManager);
        permission.setRole("Project Manager");
        permission.setIsDeleted(false);
        permission.setCreatedAt(java.time.Instant.now());
        permission.setCreatedBy(CommonUtils.getCurrentUserName());
        projectPermissionRepo.save(permission);

        return savedProject.getId();
    }

    @Override
    public void updateProject(Integer id, ProjectDTO.UpdateProjectRequest dto) {
        ProjectEntity projectUpdate = projectRepo.findByIdAndIsDeletedFalse(id);
        if (projectUpdate == null) {
            throw new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Không tìm thấy dự án id: " + id);
        }

        //1.Old snap
        ObjectNode oldSnap = CommonUtils.MAPPER.createObjectNode();
        ArrayNode newHistory = CommonUtils.appendHistory(projectUpdate.getHistory(), oldSnap);
        projectUpdate.setHistory(newHistory);

        //2.Update field
        copyUpdateFields(dto, projectUpdate);
        projectUpdate.setUpdatedAt(LocalDateTime.now());
        projectUpdate.setUpdatedBy(CommonUtils.getCurrentUserName());
        projectRepo.save(projectUpdate);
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
    public PaginatedResponse<ProjectDTO.ProjectListResponse> listProjects(
            String searchName,
            String companyName,
            String type,
            String sortBy,
            String sortDir,
            int page,
            int size
    ) {
        Sort sort = Sort.by(StringUtils.hasText(sortBy) ? sortBy : "name");
        sort = "asc".equalsIgnoreCase(sortDir) ? sort.ascending() : sort.descending();
        Pageable pageable = PageRequest.of(page, size, sort);

        Page<ProjectEntity> projectPage = projectRepo.findAll(pageable);
        List<ProjectEntity> projects = projectPage.getContent();

        List<ProjectDTO.ProjectListItem> list = projects.stream()
                .filter(project -> {
                    if (Boolean.TRUE.equals(project.getIsDeleted())) {
                        return false;
                    }

                    boolean matchesName = true;
                    if (StringUtils.hasText(searchName)) {
                        matchesName = project.getName() != null && project.getName().toLowerCase().contains(searchName.toLowerCase());
                    }

                    boolean matchesCompany = true;
                    if (StringUtils.hasText(companyName)) {
                        matchesCompany = project.getCompanies() != null && companyName.equals(project.getCompanies().getName());
                    }

                    boolean matchesType = true;
                    if (StringUtils.hasText(type)) {
                        matchesType = type.equals(project.getType());
                    }

                    return matchesName && matchesCompany && matchesType;
                })
                .map(project -> {
                    UsersDTO.UserSearchItemDTO projectManagerDTO = projectPermissionRepo.findAll().stream()
                            .filter(p -> p.getProjects().getId().equals(project.getId()) && "Project Manager".equalsIgnoreCase(p.getRole()) && !Boolean.TRUE.equals(p.getIsDeleted()))
                            .map(ProjectPermissionEntity::getUsers)
                            .findFirst()
                            .map(userEntity -> new UsersDTO.UserSearchItemDTO(
                                    userEntity.getId(),
                                    userEntity.getUsername(),
                                    CommonUtil.generateFullName(userEntity.getUserInfo()),
                                    userEntity.getAvatarUrl()
                            ))
                            .orElse(null);

                    DepartmentDTO.DepartmentListItem departmentDTO = null;
                    if (project.getDepartments() != null) {
                        departmentDTO = new DepartmentDTO.DepartmentListItem(
                                project.getDepartments().getId(),
                                project.getDepartments().getDepartmentCode(),
                                project.getDepartments().getName(),
                                project.getDepartments().getDepartmentHead() != null
                                        ? new UsersDTO.UserSearchItemDTO(
                                                project.getDepartments().getDepartmentHead().getId(),
                                                project.getDepartments().getDepartmentHead().getUsername(),
                                                CommonUtil.generateFullName(project.getDepartments().getDepartmentHead().getUserInfo()),
                                                project.getDepartments().getDepartmentHead().getAvatarUrl()
                                        )
                                        : null
                        );
                    }

                    String companyNameStr = project.getCompanies() != null ? project.getCompanies().getName() : null;

                    return new ProjectDTO.ProjectListItem(
                            project.getId(),
                            project.getName(),
                            project.getCode(),
                            departmentDTO,
                            companyNameStr,
                            projectManagerDTO,
                            project.getStartDate(),
                            project.getEndDate()
                    );
                })
                .collect(Collectors.toList());

        long totalItems = projectRepo.count();
        int totalPages = (int) Math.ceil((double) totalItems / size);

        return new PaginatedResponse(
                list,
                projectPage.getNumber(),
                projectPage.getSize(),
                totalItems,
                totalPages
        );
    }

    /*--------- Helper copy fields ----------*/
    private void copyCreateFields(ProjectDTO.CreateProjectRequest src, ProjectEntity projectEntity) {
        projectEntity.setCode(src.code());
        projectEntity.setName(src.name());
        projectEntity.setDescription(src.description());
        projectEntity.setStartDate(src.startDate());
        projectEntity.setEndDate(src.endDate());
        projectEntity.setType(src.type());
        projectEntity.setFundingSource(src.fundingSource());
        projectEntity.setInvestorName(src.investorName());
        projectEntity.setLinkFolder(src.linkFolder());
        projectEntity.setEstimatedStartDate(src.estimatedStartDate());
        projectEntity.setEstimatedEndDate(src.estimatedEndDate());
        projectEntity.setWarrantyEndDate(src.warrantyEndDate());

        if (src.departmentsId() != null) {
            DepartmentEntity department = departmentRepo.findByIdAndIsDeletedFalse(src.departmentsId());
            if (department == null) {
                throw new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Không tìm thấy phòng ban với ID: " + src.departmentsId());
            }
            projectEntity.setDepartments(department);
        }

        if (src.companiesId() != null) {
            CompanyEntity company = companyRepo.findByIdAndIsDeletedFalse(src.companiesId());
            if(company == null) {
                throw new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Không tìm thấy công ty với ID: " + src.companiesId());
            }
            projectEntity.setCompanies(company);
        }
    }

    private void copyUpdateFields(ProjectDTO.UpdateProjectRequest src, ProjectEntity projectEntity) {
        projectEntity.setCode(src.code());
        projectEntity.setName(src.name());
        projectEntity.setDescription(src.description());
        projectEntity.setStartDate(src.startDate());
        projectEntity.setEndDate(src.endDate());
        projectEntity.setType(src.type());
        projectEntity.setFundingSource(src.fundingSource());
        projectEntity.setInvestorName(src.investorName());
        projectEntity.setLinkFolder(src.linkFolder());
        projectEntity.setEstimatedStartDate(src.estimatedStartDate());
        projectEntity.setEstimatedEndDate(src.estimatedEndDate());
        projectEntity.setWarrantyEndDate(src.warrantyEndDate());

        if (src.departmentsId() != null) {
            DepartmentEntity department = departmentRepo.findByIdAndIsDeletedFalse(src.departmentsId());
            if (department == null) {
                throw new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Không tìm thấy phòng ban với ID: " + src.departmentsId());
            }
            projectEntity.setDepartments(department);
        }

        if (src.companiesId() != null) {
            CompanyEntity company = companyRepo.findByIdAndIsDeletedFalse(src.companiesId());
            if(company == null) {
                throw new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Không tìm thấy công ty với ID: " + src.companiesId());
            }
            projectEntity.setCompanies(company);
        }
    }
}
