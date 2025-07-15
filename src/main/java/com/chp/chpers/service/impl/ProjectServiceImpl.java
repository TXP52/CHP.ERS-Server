package com.chp.chpers.service.impl;

import com.chp.chpers.common.constant.ErrorEnum;
import com.chp.chpers.common.constant.TaskEnum;
import com.chp.chpers.common.event.approval.ApprovalExecutedEvent;
import com.chp.chpers.common.exception.APIException;
import com.chp.chpers.common.util.CommonUtil;
import com.chp.chpers.config.approval.ApprovalContext;
import com.chp.chpers.dto.DepartmentDTO;
import com.chp.chpers.dto.ProjectDTO;
import com.chp.chpers.dto.UsersDTO;
import com.chp.chpers.entity.*;
import com.chp.chpers.model.PaginatedResponse;
import com.chp.chpers.repository.*;
import com.chp.chpers.service.ProjectService;
import com.chp.chpers.util.CommonUtils;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ProjectServiceImpl implements ProjectService {

    private final ProjectRepository projectRepo;
    private final ProjectPermissionRepository projectPermissionRepo;
    private final UserRepository userRepo;
    private final DepartmentRepository departmentRepo;
    private final CompanyRepository companyRepo;
    private final ObjectMapper objectMapper;
    private final UserTaskRepository userTaskRepo;
    private final TaskRepository taskRepo;

    @Transactional
    @Override
    public Integer createProject(ProjectDTO.CreateProjectRequest dto) {
        // Find the user designated as the project manager.
        UserEntity projectManager = userRepo.findById(dto.projectManagerId())
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND,
                        "Không tìm thấy projectManagerId: " + dto.projectManagerId()));

        // Create and populate the new project entity.
        ProjectEntity project = new ProjectEntity();
        copyCreateFields(dto, project);
        project.setCode(generateProjectCode(dto.startDate()));
        project.setCreatedAt(LocalDateTime.now());
        project.setCreatedBy(CommonUtils.getCurrentUserName());
        project.setIsDeleted(false);

        // Handle parent project
        if (dto.parentId() != null) {
            ProjectEntity parentProject = projectRepo.findByIdAndIsDeletedFalse(dto.parentId());
            if (parentProject == null) {
                throw new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Không tìm thấy dự án cha với ID: " + dto.parentId());
            }
            project.setParent(parentProject);
        }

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

    @Transactional
    @Override
    public void updateProject(Integer id, ProjectDTO.UpdateProjectRequest dto) {
        // Find the project by ID, ensuring it's not deleted.
        ProjectEntity projectUpdate = projectRepo.findByIdAndIsDeletedFalse(id);
        if (projectUpdate == null) {
            throw new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Không tìm thấy dự án id: " + id);
        }

        // Handle project manager update only if projectManagerId is provided
        if (dto.projectManagerId() != null) {
            var currentPMPermissionOpt = projectPermissionRepo.findAll().stream()
                    .filter(p -> p.getProjects().getId().equals(id) && "Project Manager".equalsIgnoreCase(p.getRole()) && !Boolean.TRUE.equals(p.getIsDeleted()))
                    .findFirst();

            // If PM is being changed, or if there was no PM before.
            if (currentPMPermissionOpt.isEmpty() || !currentPMPermissionOpt.get().getUsers().getId().equals(dto.projectManagerId())) {
                // Disable old PM permission if it exists
                currentPMPermissionOpt.ifPresent(permission -> {
                    permission.setIsDeleted(true);
                    permission.setUpdatedAt(java.time.Instant.now());
                    permission.setUpdatedBy(CommonUtils.getCurrentUserName());
                    projectPermissionRepo.save(permission);
                });

                // Find new PM user
                UserEntity newProjectManager = userRepo.findById(dto.projectManagerId())
                        .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND,
                                "Không tìm thấy projectManagerId: " + dto.projectManagerId()));

                // Check if new PM already has permission for this project
                var newPMPermissionOpt = projectPermissionRepo.findAll().stream()
                        .filter(p -> p.getProjects().getId().equals(id) && p.getUsers().getId().equals(dto.projectManagerId()))
                        .findFirst();

                if (newPMPermissionOpt.isPresent()) {
                    // Update existing permission
                    ProjectPermissionEntity newPermission = newPMPermissionOpt.get();
                    newPermission.setRole("Project Manager");
                    newPermission.setIsDeleted(false);
                    newPermission.setUpdatedAt(java.time.Instant.now());
                    newPermission.setUpdatedBy(CommonUtils.getCurrentUserName());
                    projectPermissionRepo.save(newPermission);
                } else {
                    // Create new permission
                    ProjectPermissionEntity permission = new ProjectPermissionEntity();
                    permission.setProjects(projectUpdate);
                    permission.setUsers(newProjectManager);
                    permission.setRole("Project Manager");
                    permission.setIsDeleted(false);
                    permission.setCreatedAt(java.time.Instant.now());
                    permission.setCreatedBy(CommonUtils.getCurrentUserName());
                    projectPermissionRepo.save(permission);
                }
            }
        }

        // 1. Create a snapshot of the current state for history tracking.
        ObjectNode oldSnap = CommonUtils.toProjectSnapshot(projectUpdate);
        ArrayNode newHistory = CommonUtils.appendHistory(projectUpdate.getHistory(), oldSnap);
        projectUpdate.setHistory(newHistory);

        copyUpdateFields(dto, projectUpdate);
        projectUpdate.setUpdatedAt(LocalDateTime.now());
        projectUpdate.setUpdatedBy(CommonUtils.getCurrentUserName());
        projectRepo.save(projectUpdate);
    }

    @Transactional
    @Override
    public void disableProject(Integer id) {
        // Find the project by ID, ensuring it's not already deleted.
        ProjectEntity project = projectRepo.findByIdAndIsDeletedFalse(id);
        if (project == null) {
            throw new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Không tìm thấy dự án id: " + id);
        }

        // Mark the project as deleted.
        project.setIsDeleted(true);
        project.setUpdatedAt(LocalDateTime.now());
        project.setUpdatedBy(CommonUtils.getCurrentUserName());
        projectRepo.save(project);

        // Find and disable all active project permissions for this project.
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
    public void restoreProject(Integer id) {
        // Find the project by ID, even if it's marked as deleted.
        ProjectEntity project = projectRepo.findById(id)
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Không tìm thấy dự án id: " + id));

        // Check if the project is actually deleted.
        if (!Boolean.TRUE.equals(project.getIsDeleted())) {
            throw new APIException(ErrorEnum.BAD_REQUEST, "Dự án này không bị vô hiệu hoá.");
        }

        // Mark the project as not deleted.
        project.setIsDeleted(false);
        project.setUpdatedAt(LocalDateTime.now());
        project.setUpdatedBy(CommonUtils.getCurrentUserName());
        projectRepo.save(project);

        // Find and restore all disabled project permissions for this project.
        var permissions = projectPermissionRepo.findAll().stream()
                .filter(p -> p.getProjects().getId().equals(id) && Boolean.TRUE.equals(p.getIsDeleted()))
                .toList();
        for (ProjectPermissionEntity permission : permissions) {
            permission.setIsDeleted(false);
            permission.setUpdatedAt(java.time.Instant.now());
            permission.setUpdatedBy(CommonUtils.getCurrentUserName());
        }
        if (!permissions.isEmpty()) {
            projectPermissionRepo.saveAll(permissions);
        }
    }

    @Override
    public ProjectDTO.ProjectDetail getProjectDetail(Integer id) {
        // Find the project by ID, ensuring it's not deleted.
        ProjectEntity project = projectRepo.findByIdAndIsDeletedFalse(id);
        if (project == null) {
            throw new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Không tìm thấy dự án id: " + id);
        }

        // Find the project manager for the current project.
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

        // Create a DTO for the project's department, if it exists.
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

        // Get the company name, if it exists.
        String companyNameStr = project.getCompanies() != null ? project.getCompanies().getName() : null;

        // Fetch and map child projects recursively
        List<ProjectDTO.ProjectHierarchyItem> childProjectItems = getChildProjectsRecursive(id);

        // Create and return the final detail DTO including child projects
        return new ProjectDTO.ProjectDetail(
                project.getId(),
                project.getName(),
                project.getCode(),
                project.getDescription(),
                projectManagerDTO,
                project.getStartDate(),
                project.getEndDate(),
                project.getType(),
                project.getFundingSource(),
                project.getInvestorName(),
                departmentDTO,
                companyNameStr,
                project.getLinkFolder(),
                project.getEstimatedStartDate(),
                project.getEstimatedEndDate(),
                project.getWarrantyEndDate(),
                childProjectItems // Pass the list of child projects
        );
    }

    private List<ProjectDTO.ProjectHierarchyItem> getChildProjectsRecursive(Integer parentId) {
        List<ProjectEntity> childEntities = projectRepo.findByParent_IdAndIsDeletedFalse(parentId);
        if (childEntities == null || childEntities.isEmpty()) {
            return new ArrayList<>();
        }

        List<Integer> childProjectIds = childEntities.stream().map(ProjectEntity::getId).toList();

        // Fetch managers for all child projects in one query
        Map<Integer, UserEntity> childProjectIdToManagerMap = projectPermissionRepo.findAll().stream()
                .filter(p -> childProjectIds.contains(p.getProjects().getId())
                        && "Project Manager".equalsIgnoreCase(p.getRole())
                        && !Boolean.TRUE.equals(p.getIsDeleted()))
                .collect(Collectors.toMap(p -> p.getProjects().getId(), ProjectPermissionEntity::getUsers, (u1, u2) -> u1));

        return childEntities.stream().map(child -> {
            UserEntity pm = childProjectIdToManagerMap.get(child.getId());
            UsersDTO.UserSearchItemDTO pmDto = null;
            if (pm != null) {
                pmDto = new UsersDTO.UserSearchItemDTO(
                        pm.getId(),
                        pm.getUsername(),
                        CommonUtil.generateFullName(pm.getUserInfo()),
                        pm.getAvatarUrl()
                );
            }

            String childCompanyName = child.getCompanies() != null ? child.getCompanies().getName() : null;

            DepartmentDTO.DepartmentListItem childDepartmentDTO = null;
            if (child.getDepartments() != null) {
                childDepartmentDTO = new DepartmentDTO.DepartmentListItem(
                        child.getDepartments().getId(),
                        child.getDepartments().getDepartmentCode(),
                        child.getDepartments().getName(),
                        null // Avoid fetching department head for children for performance
                );
            }

            return new ProjectDTO.ProjectHierarchyItem(
                    child.getId(),
                    child.getName(),
                    child.getCode(),
                    childDepartmentDTO,
                    childCompanyName,
                    pmDto,
                    child.getStartDate(),
                    child.getEndDate(),
                    child.getIsDeleted(),
                    child.getParent() != null ? child.getParent().getId() : null,
                    child.getParent() != null ? child.getParent().getName() : null,
                    getChildProjectsRecursive(child.getId()) // Recursive call
            );
        }).collect(Collectors.toList());
    }

    @Override
    public PaginatedResponse<ProjectDTO.ProjectListResponse> getProjectList(
            String searchName,
            String companyName,
            String type,
            String sortBy,
            String sortDir,
            int page,
            int size
    ) {
        // 1. Define sorting and pagination
        Sort primarySort = Sort.by(Sort.Direction.ASC, "isDeleted");
        Sort secondarySort = Sort.by(StringUtils.hasText(sortBy) ? sortBy : "name");
        secondarySort = "asc".equalsIgnoreCase(sortDir) ? secondarySort.ascending() : secondarySort.descending();
        Sort finalSort = primarySort.and(secondarySort);
        Pageable pageable = PageRequest.of(page, size, finalSort);

        // 2. Create specification for dynamic filtering
        Specification<ProjectEntity> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (StringUtils.hasText(searchName)) {
                String likePattern = "%" + searchName.toLowerCase() + "%";
                Predicate namePredicate = cb.like(cb.lower(root.get("name")), likePattern);
                Predicate codePredicate = cb.like(cb.lower(root.get("code")), likePattern);
                predicates.add(cb.or(namePredicate, codePredicate));
            }

            if (StringUtils.hasText(companyName)) {
                Join<ProjectEntity, CompanyEntity> companyJoin = root.join("companies", JoinType.LEFT);
                predicates.add(cb.like(cb.lower(companyJoin.get("name")), "%" + companyName.toLowerCase() + "%"));
            }

            if (StringUtils.hasText(type)) {
                predicates.add(cb.equal(root.get("type"), type));
            }

            query.distinct(true);
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        // 3. Fetch paginated data from repository
        Page<ProjectEntity> projectPage = projectRepo.findAll(spec, pageable);
        List<ProjectEntity> projects = projectPage.getContent();

        // 4. Fetch project managers in a single query to avoid N+1
        List<Integer> projectIds = projects.stream().map(ProjectEntity::getId).toList();
        Map<Integer, UserEntity> projectIdToManagerMap = projectPermissionRepo.findAll().stream()
                .filter(p -> projectIds.contains(p.getProjects().getId())
                        && "Project Manager".equalsIgnoreCase(p.getRole())
                        && !Boolean.TRUE.equals(p.getIsDeleted()))
                .collect(Collectors.toMap(p -> p.getProjects().getId(), ProjectPermissionEntity::getUsers, (u1, u2) -> u1));

        // 5. Map entities to DTOs
        List<ProjectDTO.ProjectListItem> projectListItems = projects.stream()
                .map(project -> {
                    DepartmentDTO.DepartmentListItem departmentDTO = null;
                    if (project.getDepartments() != null) {
                        DepartmentEntity department = project.getDepartments();
                        UsersDTO.UserSearchItemDTO departmentHeadDTO = null;
                        if (department.getDepartmentHead() != null) {
                            UserEntity head = department.getDepartmentHead();
                            departmentHeadDTO = new UsersDTO.UserSearchItemDTO(
                                    head.getId(),
                                    head.getUsername(),
                                    CommonUtil.generateFullName(head.getUserInfo()),
                                    head.getAvatarUrl()
                            );
                        }
                        departmentDTO = new DepartmentDTO.DepartmentListItem(
                                department.getId(),
                                department.getDepartmentCode(),
                                department.getName(),
                                departmentHeadDTO
                        );
                    }

                    String companyNameStr = project.getCompanies() != null ? project.getCompanies().getName() : null;

                    UserEntity pmUser = projectIdToManagerMap.get(project.getId());
                    UsersDTO.UserSearchItemDTO projectManagerDTO = null;
                    if (pmUser != null) {
                        projectManagerDTO = new UsersDTO.UserSearchItemDTO(
                                pmUser.getId(),
                                pmUser.getUsername(),
                                CommonUtil.generateFullName(pmUser.getUserInfo()),
                                pmUser.getAvatarUrl()
                        );
                    }

                    //Get parent project name and id if exists
                    Integer parentId = project.getParent() != null ? project.getParent().getId() : null;
                    String parentName = project.getParent() != null ? project.getParent().getName() : null;

                    return new ProjectDTO.ProjectListItem(
                            project.getId(),
                            project.getName(),
                            project.getCode(),
                            departmentDTO,
                            companyNameStr,
                            projectManagerDTO,
                            project.getStartDate(),
                            project.getEndDate(),
                            project.getIsDeleted(),
                            parentId,
                            parentName
                    );
                }).collect(Collectors.toList());

        // 6. Construct the final paginated response
        ProjectDTO.ProjectListResponse listResponse = new ProjectDTO.ProjectListResponse(projectListItems);

        return new PaginatedResponse<>(
                List.of(listResponse),
                projectPage.getNumber(),
                projectPage.getSize(),
                projectPage.getTotalElements(),
                projectPage.getTotalPages()
        );
    }

    @Override
    public PaginatedResponse<ProjectDTO.ProjectListResponse> getProjectsByDepartment(
            Integer departmentId,
            String searchName,
            String sortBy,
            String sortDir,
            int page,
            int size
    ) {
        // 1. Check if department exists
        if (!departmentRepo.existsById(departmentId)) {
            throw new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Không tìm thấy phòng ban với ID: " + departmentId);
        }

        // 2. Define sorting and pagination
        Sort primarySort = Sort.by(Sort.Direction.ASC, "isDeleted");
        Sort secondarySort = Sort.by(StringUtils.hasText(sortBy) ? sortBy : "name");
        secondarySort = "asc".equalsIgnoreCase(sortDir) ? secondarySort.ascending() : secondarySort.descending();
        Sort finalSort = primarySort.and(secondarySort);
        Pageable pageable = PageRequest.of(page, size, finalSort);

        // 3. Create specification for filtering by department and searchName
        Specification<ProjectEntity> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("departments").get("id"), departmentId));

            // Add searchName filter logic
            if (StringUtils.hasText(searchName)) {
                String likePattern = "%" + searchName.toLowerCase() + "%";
                Predicate namePredicate = cb.like(cb.lower(root.get("name")), likePattern);
                Predicate codePredicate = cb.like(cb.lower(root.get("code")), likePattern);
                predicates.add(cb.or(namePredicate, codePredicate));
            }

            query.distinct(true);
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        // 4. Fetch paginated data
        Page<ProjectEntity> projectPage = projectRepo.findAll(spec, pageable);
        List<ProjectEntity> projects = projectPage.getContent();

        // 5. Fetch project managers in a single query to avoid N+1
        List<Integer> projectIds = projects.stream().map(ProjectEntity::getId).toList();
        Map<Integer, UserEntity> projectIdToManagerMap = projectPermissionRepo.findAll().stream()
                .filter(p -> projectIds.contains(p.getProjects().getId())
                        && "Project Manager".equalsIgnoreCase(p.getRole())
                        && !Boolean.TRUE.equals(p.getIsDeleted()))
                .collect(Collectors.toMap(p -> p.getProjects().getId(), ProjectPermissionEntity::getUsers, (u1, u2) -> u1));

        // 6. Map entities to DTOs
        List<ProjectDTO.ProjectListItem> projectListItems = projects.stream()
                .map(project -> {
                    DepartmentDTO.DepartmentListItem departmentDTO = null;
                    if (project.getDepartments() != null) {
                        DepartmentEntity department = project.getDepartments();
                        UsersDTO.UserSearchItemDTO departmentHeadDTO = null;
                        if (department.getDepartmentHead() != null) {
                            UserEntity head = department.getDepartmentHead();
                            departmentHeadDTO = new UsersDTO.UserSearchItemDTO(
                                    head.getId(),
                                    head.getUsername(),
                                    CommonUtil.generateFullName(head.getUserInfo()),
                                    head.getAvatarUrl()
                            );
                        }
                        departmentDTO = new DepartmentDTO.DepartmentListItem(
                                department.getId(),
                                department.getDepartmentCode(),
                                department.getName(),
                                departmentHeadDTO
                        );
                    }

                    String companyNameStr = project.getCompanies() != null ? project.getCompanies().getName() : null;

                    UserEntity pmUser = projectIdToManagerMap.get(project.getId());
                    UsersDTO.UserSearchItemDTO projectManagerDTO = null;
                    if (pmUser != null) {
                        projectManagerDTO = new UsersDTO.UserSearchItemDTO(
                                pmUser.getId(),
                                pmUser.getUsername(),
                                CommonUtil.generateFullName(pmUser.getUserInfo()),
                                pmUser.getAvatarUrl()
                        );
                    }

                    //Get parent project name and id if exists
                    Integer parentId = project.getParent() != null ? project.getParent().getId() : null;
                    String parentName = project.getParent() != null ? project.getParent().getName() : null;

                    return new ProjectDTO.ProjectListItem(
                            project.getId(),
                            project.getName(),
                            project.getCode(),
                            departmentDTO,
                            companyNameStr,
                            projectManagerDTO,
                            project.getStartDate(),
                            project.getEndDate(),
                            project.getIsDeleted(),
                            parentId,
                            parentName
                    );
                }).collect(Collectors.toList());

        // 7. Construct the final paginated response
        ProjectDTO.ProjectListResponse listResponse = new ProjectDTO.ProjectListResponse(projectListItems);

        return new PaginatedResponse<>(
                List.of(listResponse),
                projectPage.getNumber(),
                projectPage.getSize(),
                projectPage.getTotalElements(),
                projectPage.getTotalPages()
        );
    }

    @Override
    public PaginatedResponse<ProjectDTO.ProjectListResponse> getProjectsByCompany(
            Integer companyId,
            String searchName,
            String sortBy,
            String sortDir,
            int page,
            int size
    ) {
        // 1. Check if company exists
        if (!companyRepo.existsById(companyId)) {
            throw new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Không tìm thấy công ty với ID: " + companyId);
        }

        // 2. Define sorting and pagination
        Sort primarySort = Sort.by(Sort.Direction.ASC, "isDeleted");
        Sort secondarySort = Sort.by(StringUtils.hasText(sortBy) ? sortBy : "name");
        secondarySort = "asc".equalsIgnoreCase(sortDir) ? secondarySort.ascending() : secondarySort.descending();
        Sort finalSort = primarySort.and(secondarySort);
        Pageable pageable = PageRequest.of(page, size, finalSort);

        // 3. Create specification for filtering by company and searchName
        Specification<ProjectEntity> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("companies").get("id"), companyId));

            // Add searchName filter logic
            if (StringUtils.hasText(searchName)) {
                String likePattern = "%" + searchName.toLowerCase() + "%";
                Predicate namePredicate = cb.like(cb.lower(root.get("name")), likePattern);
                Predicate codePredicate = cb.like(cb.lower(root.get("code")), likePattern);
                predicates.add(cb.or(namePredicate, codePredicate));
            }

            query.distinct(true);
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        // 4. Fetch paginated data
        Page<ProjectEntity> projectPage = projectRepo.findAll(spec, pageable);
        List<ProjectEntity> projects = projectPage.getContent();

        // 5. Fetch project managers in a single query to avoid N+1
        List<Integer> projectIds = projects.stream().map(ProjectEntity::getId).toList();
        Map<Integer, UserEntity> projectIdToManagerMap = projectPermissionRepo.findAll().stream()
                .filter(p -> projectIds.contains(p.getProjects().getId())
                        && "Project Manager".equalsIgnoreCase(p.getRole())
                        && !Boolean.TRUE.equals(p.getIsDeleted()))
                .collect(Collectors.toMap(p -> p.getProjects().getId(), ProjectPermissionEntity::getUsers, (u1, u2) -> u1));

        // 6. Map entities to DTOs
        List<ProjectDTO.ProjectListItem> projectListItems = projects.stream()
                .map(project -> {
                    DepartmentDTO.DepartmentListItem departmentDTO = null;
                    if (project.getDepartments() != null) {
                        DepartmentEntity department = project.getDepartments();
                        UsersDTO.UserSearchItemDTO departmentHeadDTO = null;
                        if (department.getDepartmentHead() != null) {
                            UserEntity head = department.getDepartmentHead();
                            departmentHeadDTO = new UsersDTO.UserSearchItemDTO(
                                    head.getId(),
                                    head.getUsername(),
                                    CommonUtil.generateFullName(head.getUserInfo()),
                                    head.getAvatarUrl()
                            );
                        }
                        departmentDTO = new DepartmentDTO.DepartmentListItem(
                                department.getId(),
                                department.getDepartmentCode(),
                                department.getName(),
                                departmentHeadDTO
                        );
                    }

                    String companyNameStr = project.getCompanies() != null ? project.getCompanies().getName() : null;

                    UserEntity pmUser = projectIdToManagerMap.get(project.getId());
                    UsersDTO.UserSearchItemDTO projectManagerDTO = null;
                    if (pmUser != null) {
                        projectManagerDTO = new UsersDTO.UserSearchItemDTO(
                                pmUser.getId(),
                                pmUser.getUsername(),
                                CommonUtil.generateFullName(pmUser.getUserInfo()),
                                pmUser.getAvatarUrl()
                        );
                    }

                    //Get parent project name and id if exists
                    Integer parentId = project.getParent() != null ? project.getParent().getId() : null;
                    String parentName = project.getParent() != null ? project.getParent().getName() : null;

                    return new ProjectDTO.ProjectListItem(
                            project.getId(),
                            project.getName(),
                            project.getCode(),
                            departmentDTO,
                            companyNameStr,
                            projectManagerDTO,
                            project.getStartDate(),
                            project.getEndDate(),
                            project.getIsDeleted(),
                            parentId,
                            parentName
                    );
                }).collect(Collectors.toList());

        // 7. Construct the final paginated response
        ProjectDTO.ProjectListResponse listResponse = new ProjectDTO.ProjectListResponse(projectListItems);

        return new PaginatedResponse<>(
                List.of(listResponse),
                projectPage.getNumber(),
                projectPage.getSize(),
                projectPage.getTotalElements(),
                projectPage.getTotalPages()
        );
    }

    @Override
    public PaginatedResponse<ProjectDTO.ProjectListResponse> getProjectsByCurrentUser(
            String searchName,
            String sortBy,
            String sortDir,
            int page,
            int size
    ) {
        // 1. Get current user's ID
        String username = CommonUtils.getCurrentUserName();
        if (!StringUtils.hasText(username)) {
            throw new APIException(ErrorEnum.UNAUTHORIZED, "Không thể xác thực người dùng.");
        }
        UserEntity currentUser = userRepo.findByUsername(username)
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Không tìm thấy người dùng: " + username));
        Integer currentUserId = currentUser.getId();

        // 2. Get project IDs the user is a member of
        List<Integer> projectIds = projectPermissionRepo.findAll().stream()
                .filter(p -> p.getUsers().getId().equals(currentUserId) && !Boolean.TRUE.equals(p.getIsDeleted()))
                .map(p -> p.getProjects().getId())
                .distinct()
                .toList();

        // If user is not in any project, return empty list
        if (projectIds.isEmpty()) {
            ProjectDTO.ProjectListResponse listResponse = new ProjectDTO.ProjectListResponse(new ArrayList<>());
            return new PaginatedResponse<>(List.of(listResponse), page, size, 0, 0);
        }

        // 3. Define sorting and pagination
        Sort primarySort = Sort.by(Sort.Direction.ASC, "isDeleted");
        Sort secondarySort = Sort.by(StringUtils.hasText(sortBy) ? sortBy : "name");
        secondarySort = "asc".equalsIgnoreCase(sortDir) ? secondarySort.ascending() : secondarySort.descending();
        Sort finalSort = primarySort.and(secondarySort);
        Pageable pageable = PageRequest.of(page, size, finalSort);

        // 4. Create specification for filtering
        Specification<ProjectEntity> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(root.get("id").in(projectIds));

            // Add searchName filter logic
            if (StringUtils.hasText(searchName)) {
                String likePattern = "%" + searchName.toLowerCase() + "%";
                Predicate namePredicate = cb.like(cb.lower(root.get("name")), likePattern);
                Predicate codePredicate = cb.like(cb.lower(root.get("code")), likePattern);
                predicates.add(cb.or(namePredicate, codePredicate));
            }

            query.distinct(true);
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        // 5. Fetch paginated data
        Page<ProjectEntity> projectPage = projectRepo.findAll(spec, pageable);
        List<ProjectEntity> projects = projectPage.getContent();

        // 6. Fetch project managers in a single query to avoid N+1
        List<Integer> pIdsForPM = projects.stream().map(ProjectEntity::getId).toList();
        Map<Integer, UserEntity> projectIdToManagerMap = projectPermissionRepo.findAll().stream()
                .filter(p -> pIdsForPM.contains(p.getProjects().getId())
                        && "Project Manager".equalsIgnoreCase(p.getRole())
                        && !Boolean.TRUE.equals(p.getIsDeleted()))
                .collect(Collectors.toMap(p -> p.getProjects().getId(), ProjectPermissionEntity::getUsers, (u1, u2) -> u1));

        // 7. Map entities to DTOs
        List<ProjectDTO.ProjectListItem> projectListItems = projects.stream()
                .map(project -> {
                    DepartmentDTO.DepartmentListItem departmentDTO = null;
                    if (project.getDepartments() != null) {
                        DepartmentEntity department = project.getDepartments();
                        UsersDTO.UserSearchItemDTO departmentHeadDTO = null;
                        if (department.getDepartmentHead() != null) {
                            UserEntity head = department.getDepartmentHead();
                            departmentHeadDTO = new UsersDTO.UserSearchItemDTO(
                                    head.getId(),
                                    head.getUsername(),
                                    CommonUtil.generateFullName(head.getUserInfo()),
                                    head.getAvatarUrl()
                            );
                        }
                        departmentDTO = new DepartmentDTO.DepartmentListItem(
                                department.getId(),
                                department.getDepartmentCode(),
                                department.getName(),
                                departmentHeadDTO
                        );
                    }

                    String companyNameStr = project.getCompanies() != null ? project.getCompanies().getName() : null;

                    UserEntity pmUser = projectIdToManagerMap.get(project.getId());
                    UsersDTO.UserSearchItemDTO projectManagerDTO = null;
                    if (pmUser != null) {
                        projectManagerDTO = new UsersDTO.UserSearchItemDTO(
                                pmUser.getId(),
                                pmUser.getUsername(),
                                CommonUtil.generateFullName(pmUser.getUserInfo()),
                                pmUser.getAvatarUrl()
                        );
                    }

                    //Get parent project name and id if exists
                    Integer parentId = project.getParent() != null ? project.getParent().getId() : null;
                    String parentName = project.getParent() != null ? project.getParent().getName() : null;

                    return new ProjectDTO.ProjectListItem(
                            project.getId(),
                            project.getName(),
                            project.getCode(),
                            departmentDTO,
                            companyNameStr,
                            projectManagerDTO,
                            project.getStartDate(),
                            project.getEndDate(),
                            project.getIsDeleted(),
                            parentId,
                            parentName
                    );
                }).collect(Collectors.toList());

        // 8. Construct the final paginated response
        ProjectDTO.ProjectListResponse listResponse = new ProjectDTO.ProjectListResponse(projectListItems);

        return new PaginatedResponse<>(
                List.of(listResponse),
                projectPage.getNumber(),
                projectPage.getSize(),
                projectPage.getTotalElements(),
                projectPage.getTotalPages()
        );
    }

    /*--------- Helper copy fields ----------*/
    private void copyCreateFields(ProjectDTO.CreateProjectRequest src, ProjectEntity projectEntity) {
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

    private String generateProjectCode(LocalDate startDate) {
        int year = startDate.getYear();
        String prefix = "PROJ-" + year;
        List<ProjectEntity> projectsThisYear = projectRepo.findByCodeStartingWith(prefix);
        int maxSeq = 0;
        for (ProjectEntity p : projectsThisYear) {
            try {
                String code = p.getCode();
                if (code != null && code.startsWith(prefix)) {
                    String seqStr = code.substring(prefix.length() + 1);
                    int seq = Integer.parseInt(seqStr);
                    if (seq > maxSeq) {
                        maxSeq = seq;
                    }
                }
            } catch (NumberFormatException | StringIndexOutOfBoundsException e) {
            }
        }
        int nextId = maxSeq + 1;
        return String.format("%s-%03d", prefix, nextId);
    }

    @Async
    @EventListener(ApprovalExecutedEvent.class)
    public void handleProjectApproval(ApprovalExecutedEvent event) {
        ApprovalRequestEntity request = event.getRequest();
        if (!"PROJECT".equals(request.getRequestType())) {
            return;
        }

        ApprovalContext.start();
        try {
            ProjectDTO.CreateProjectRequest dto = objectMapper.treeToValue(
                    request.getPayload(),
                    ProjectDTO.CreateProjectRequest.class
            );
            this.createProject(dto);
        } catch (Exception e) {
            throw new APIException(ErrorEnum.INTERNAL_SERVER_ERROR, "Lỗi khi xử lý sự kiện phê duyệt dự án");
        } finally {
            ApprovalContext.end();
        }
    }

    @Transactional
    @Override
    public void assignEmployeeToProject(Integer projectId, ProjectDTO.AssignEmployeeRequest req) {
        // 1. Find the project, ensure it's not deleted
        ProjectEntity project = projectRepo.findByIdAndIsDeletedFalse(projectId);
        if (project == null) {
            throw new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Không tìm thấy dự án id: " + projectId);
        }

        // 2. Find the user
        UserEntity user = userRepo.findById(req.userId())
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Không tìm thấy người dùng với ID: " + req.userId()));

        // 3. Check for existing permission. A dedicated repository method would be more efficient.
        var permissionOpt = projectPermissionRepo.findAll().stream()
                .filter(p -> p.getProjects().getId().equals(projectId) && p.getUsers().getId().equals(req.userId()))
                .findFirst();

        if (permissionOpt.isPresent()) {
            // 4a. Update existing permission
            ProjectPermissionEntity existingPermission = permissionOpt.get();
            existingPermission.setRole(req.role());
            existingPermission.setDescription(req.description());
            existingPermission.setIsDeleted(false); // Reactivate if it was deleted
            existingPermission.setUpdatedAt(java.time.Instant.now());
            existingPermission.setUpdatedBy(CommonUtils.getCurrentUserName());
            projectPermissionRepo.save(existingPermission);
        } else {
            // 4b. Create new permission
            ProjectPermissionEntity newPermission = new ProjectPermissionEntity();
            newPermission.setProjects(project);
            newPermission.setUsers(user);
            newPermission.setRole(req.role());
            newPermission.setDescription(req.description());
            newPermission.setIsDeleted(false);
            newPermission.setCreatedAt(java.time.Instant.now());
            newPermission.setCreatedBy(CommonUtils.getCurrentUserName());
            projectPermissionRepo.save(newPermission);
        }
    }

    @Override
    public PaginatedResponse<ProjectDTO.ProjectPermissionListResponse> getProjectPermissionsList(
            Integer projectId,
            String searchName,
            String sortBy,
            String sortDir,
            int page,
            int size
    ) {
        // 1. Check if project exists
        if (!projectRepo.existsById(projectId)) {
            throw new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Không tìm thấy dự án với ID: " + projectId);
        }

        // 2. Define sorting and pagination
        String sortField = "userName".equals(sortBy) ? "users.username" : "role";
        Sort sort = Sort.by(sortField);
        sort = "asc".equalsIgnoreCase(sortDir) ? sort.ascending() : sort.descending();
        Pageable pageable = PageRequest.of(page, size, sort);

        // 3. Create specification for dynamic filtering
        Specification<ProjectPermissionEntity> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("projects").get("id"), projectId));
            predicates.add(cb.isFalse(root.get("isDeleted")));

            if (StringUtils.hasText(searchName)) {
                String likePattern = "%" + searchName.toLowerCase() + "%";
                Join<ProjectPermissionEntity, UserEntity> userJoin = root.join("users");
                Join<UserEntity, UserInfoEntity> userInfoJoin = userJoin.join("userInfo", JoinType.LEFT);

                Predicate usernamePredicate = cb.like(cb.lower(userJoin.get("username")), likePattern);
                Predicate firstNamePredicate = cb.like(cb.lower(userInfoJoin.get("firstName")), likePattern);
                Predicate lastNamePredicate = cb.like(cb.lower(userInfoJoin.get("lastName")), likePattern);

                predicates.add(cb.or(usernamePredicate, firstNamePredicate, lastNamePredicate));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };

        // 4. Fetch paginated data
        Page<ProjectPermissionEntity> permissionPage = projectPermissionRepo.findAll(spec, pageable);

        // 5. Map entities to DTOs
        List<ProjectDTO.ProjectPermissionItem> permissionItems = permissionPage.getContent().stream()
                .map(p -> new ProjectDTO.ProjectPermissionItem(
                        p.getId(),
                        p.getUsers().getId(),
                        CommonUtil.generateFullName(p.getUsers().getUserInfo()),
                        p.getUsers().getAvatarUrl(),
                        p.getRole(),
                        p.getDescription()
                ))
                .collect(Collectors.toList());

        // 6. Construct the final paginated response
        ProjectDTO.ProjectPermissionListResponse listResponse = new ProjectDTO.ProjectPermissionListResponse(permissionItems);

        return new PaginatedResponse<>(
                List.of(listResponse),
                permissionPage.getNumber(),
                permissionPage.getSize(),
                permissionPage.getTotalElements(),
                permissionPage.getTotalPages()
        );
    }

    @Transactional
    @Override
    public void removeEmployeeFromProject(Integer projectId, Integer userId) {
        // 1. Find the active permission for the given project and user.
        // A dedicated repository method would be more efficient than streaming.
        ProjectPermissionEntity permission = projectPermissionRepo.findAll().stream()
                .filter(p -> p.getProjects().getId().equals(projectId)
                        && p.getUsers().getId().equals(userId)
                        && !Boolean.TRUE.equals(p.getIsDeleted()))
                .findFirst()
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND,
                        "Không tìm thấy nhân viên với ID " + userId + " trong dự án ID " + projectId));

//        // 2. Prevent removal of the Project Manager.
//        if ("Project Manager".equalsIgnoreCase(permission.getRole())) {
//            throw new APIException(ErrorEnum.BAD_REQUEST,
//                    "Không thể xoá Quản lý dự án. Vui lòng thay đổi Quản lý dự án trước.");
//        }

        // 3. Soft delete the permission.
        permission.setIsDeleted(true);
        permission.setUpdatedAt(java.time.Instant.now());
        permission.setUpdatedBy(CommonUtils.getCurrentUserName());
        projectPermissionRepo.save(permission);
    }

    @Override
    public ProjectDTO.ProjectRoleDTO getUserRoleInProject(Integer projectId, Integer userId) {
        ProjectPermissionEntity permission = projectPermissionRepo.findByProjects_IdAndUsers_IdAndIsDeletedFalse(projectId, userId)
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND,
                        "Người dùng (ID: " + userId + ") không có vai trò trong dự án (ID: " + projectId + ") hoặc dự án không tồn tại."));

        return new ProjectDTO.ProjectRoleDTO(
                userId,
                projectId,
                permission.getRole()
        );
    }

    // ========== Project Overview ==========
    @Override
    @Transactional
    public ProjectDTO.ProjectOverviewDTO getProjectOverview(Integer projectId) {
        // 1. Kiểm tra dự án tồn tại
        ProjectEntity project = projectRepo.findByIdAndIsDeletedFalse(projectId);
        if (project == null) {
            throw new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Không tìm thấy dự án id: " + projectId);
        }

        // 2. Lấy thống kê trạng thái task
        ProjectDTO.TaskStatusSummaryDTO taskSummary = getTaskStatusSummary(projectId);

        // 3. Lấy thống kê đóng góp của thành viên
        List<ProjectDTO.UserContributionDTO> userContributions = getUserContributions(projectId);

        // 4. Tổng hợp và trả về DTO cuối cùng
        return new ProjectDTO.ProjectOverviewDTO(
                project.getId(),
                project.getName(),
                project.getCode(),
                taskSummary,
                userContributions
        );
    }

    @Override
    public void updateEmployeeRoleInProject(Integer projectId, Integer userId, String roleUpdate) {
        // 1. Find the active permission for the given project and user.
        // A dedicated repository method would be more efficient than streaming.
        ProjectPermissionEntity permission = projectPermissionRepo.findAll().stream()
                .filter(p -> p.getProjects().getId().equals(projectId)
                        && p.getUsers().getId().equals(userId)
                        && !Boolean.TRUE.equals(p.getIsDeleted()))
                .findFirst()
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND,
                        "Không tìm thấy nhân viên với ID " + userId + " trong dự án ID " + projectId));
        // 2. Update the role of employee
        permission.setRole(roleUpdate);
        permission.setUpdatedAt(java.time.Instant.now());
        permission.setUpdatedBy(CommonUtils.getCurrentUserName());
        projectPermissionRepo.save(permission);
    }

    // ========== Private helper methods for project overview ==========
    private ProjectDTO.TaskStatusSummaryDTO getTaskStatusSummary(Integer projectId) {
        // Query 1: Lấy số lượng theo từng status
        List<Object[]> statusCountsRaw = taskRepo.countTasksByStatusForProject(projectId);
        Map<Integer, Long> statusCounts = statusCountsRaw.stream()
                .collect(Collectors.toMap(
                        row -> (Integer) row[0],
                        row -> (Long) row[1]
                ));

        // Query 2: Lấy số lượng task quá hạn
        long overdueTasks = taskRepo.countOverdueTasks(
                projectId,
                TaskEnum.Status.COMPLETED.getCode(),
                LocalDate.now()
        );

        // Map kết quả vào DTO
        long assigned = statusCounts.getOrDefault(TaskEnum.Status.ASSIGNED.getCode(), 0L);
        long inProgress = statusCounts.getOrDefault(TaskEnum.Status.IN_PROGRESS.getCode(), 0L);
        long completed = statusCounts.getOrDefault(TaskEnum.Status.COMPLETED.getCode(), 0L);
        long onHold = statusCounts.getOrDefault(TaskEnum.Status.ON_HOLD.getCode(), 0L);
        long behindSchedule = statusCounts.getOrDefault(TaskEnum.Status.BEHIND_SCHEDULE.getCode(), 0L);
        long total = assigned + inProgress + completed + onHold + behindSchedule;

        return new ProjectDTO.TaskStatusSummaryDTO(
                total, assigned, inProgress, completed, onHold, behindSchedule, overdueTasks
        );
    }

    private List<ProjectDTO.UserContributionDTO> getUserContributions(Integer projectId) {
        // Query 1: Lấy danh sách thành viên của dự án
        List<ProjectPermissionEntity> members = projectPermissionRepo.findAllMembersByProjectId(projectId);
        if (members.isEmpty()) {
            return Collections.emptyList();
        }

        List<Integer> memberIds = members.stream().map(p -> p.getUsers().getId()).collect(Collectors.toList());

        // Query 2: Lấy số lượng task mỗi người dùng phụ trách
        List<Object[]> userTaskCountsRaw = userTaskRepo.countTasksPerUserInProject(projectId, memberIds);
        Map<Integer, Long> userTaskCounts = userTaskCountsRaw.stream()
                .collect(Collectors.toMap(
                        row -> (Integer) row[0],
                        row -> (Long) row[1]
                ));

        // Map kết quả vào DTO
        return members.stream().map(permission -> {
            UserEntity user = permission.getUsers();
            return new ProjectDTO.UserContributionDTO(
                    user.getId(),
                    user.getUsername(),
                    CommonUtil.generateFullName(user.getUserInfo()),
                    user.getAvatarUrl(),
                    userTaskCounts.getOrDefault(user.getId(), 0L)
            );
        }).collect(Collectors.toList());
    }
}
