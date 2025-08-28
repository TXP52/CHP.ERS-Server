package com.chp.chpers.service.impl;

import com.chp.chpers.common.constant.ErrorEnum;
import com.chp.chpers.common.constant.ProjectRoleEnum;
import com.chp.chpers.common.constant.ProjectStatusEnum;
import com.chp.chpers.common.constant.TaskEnum;
import com.chp.chpers.common.event.approval.ApprovalExecutedEvent;
import com.chp.chpers.common.event.category.ProjectCreatedEvent;
import com.chp.chpers.common.event.category.ProjectUpdatedEvent;
import com.chp.chpers.common.event.project.*;
import com.chp.chpers.common.event.user.UserPromotedEvent;
import com.chp.chpers.common.exception.APIException;
import com.chp.chpers.common.exception.ApprovalPendingException;
import com.chp.chpers.common.util.CommonUtil;
import com.chp.chpers.config.approval.ApprovalContext;
import com.chp.chpers.config.approval.RequiresApproval;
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
import org.springframework.transaction.annotation.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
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
import java.util.*;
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
    private final ApplicationEventPublisher eventPublisher;
    private final ApprovalRequestRepository approvalRepo;

    @Transactional(noRollbackFor = ApprovalPendingException.class)
    @Override
    @RequiresApproval(
            resourceCode = "PROJECT",
            descriptionTemplate = "Yêu cầu tạo dự án '{{name}}' do '{{projectManager.fullName}}' quản lý",
            targetMethodName = "createProject")
    public Integer createProject(ProjectDTO.CreateProjectPayload dto) {
        UserEntity projectManager = userRepo.findById(dto.projectManagerId())
                .orElseThrow(() -> new APIException(ErrorEnum.PROJECT_MANAGER_NOT_FOUND,
                        "Không tìm thấy projectManagerId: " + dto.projectManagerId()));

        ProjectEntity project = new ProjectEntity();

        copyCreateFieldsFromPayload(dto, project);

        project.setCode(generateProjectCode(dto.startDate()));
        project.setCreatedAt(LocalDateTime.now());
        project.setCreatedBy(CommonUtils.getCurrentUserName());
        project.setIsDeleted(false);
        project.setStatus(ProjectStatusEnum.ASSIGNED.getCode());
        project.setCompletionPercentage(0);

        if (dto.parentId() != null) {
            ProjectEntity parentProject = projectRepo.findByIdAndIsDeletedFalse(dto.parentId());
            if (parentProject == null) {
                throw new APIException(ErrorEnum.PARENT_PROJECT_NOT_FOUND, "Không tìm thấy dự án cha với ID: " + dto.parentId());
            }
            project.setParent(parentProject);
        }

        if (dto.startDate() != null && dto.endDate() != null && dto.startDate().isAfter(dto.endDate())) {
            throw new APIException(ErrorEnum.ENDDATE_GREATER_THAN_STARTDATE, "Ngày bắt đầu không được sau ngày kết thúc.");
        }

        ProjectEntity savedProject = projectRepo.save(project);


        // 4. Tạo quyền mặc định cho quản lý dự án.
        ProjectPermissionEntity permission = new ProjectPermissionEntity();
        permission.setProjects(savedProject);
        permission.setUsers(projectManager);
        // Gán vai trò là Giám đốc dự án (mã 0)
        permission.setRole(String.valueOf(ProjectRoleEnum.PROJECT_DIRECTOR.getCode()));
        permission.setIsDeleted(false);
        permission.setCreatedAt(java.time.Instant.now());
        permission.setCreatedBy(CommonUtils.getCurrentUserName());
        projectPermissionRepo.save(permission);

        // Phát các sự kiện thông báo
        String actorUsername = CommonUtils.getCurrentUserName();

        eventPublisher.publishEvent(new ProjectCreatedEvent(
                this,
                savedProject.getId(),
                savedProject.getName(),
                savedProject.getType()
        ));

        eventPublisher.publishEvent(new ManagerAssignedToProjectEvent(
                this,
                savedProject.getId(),
                savedProject.getName(),
                projectManager.getId(),
                actorUsername
        ));

        if (savedProject.getDepartments() != null) {
            eventPublisher.publishEvent(new DepartmentAssignedToProjectEvent(
                    this, savedProject.getId(), savedProject.getDepartments().getId(), actorUsername
            ));
        }

        if (savedProject.getCompanies() != null) {
            eventPublisher.publishEvent(new CompanyAssignedToProjectEvent(
                    this, savedProject.getId(), savedProject.getCompanies().getId(), actorUsername
            ));
        }
        eventPublisher.publishEvent(new UserPromotedEvent(
                this, projectManager.getId(), actorUsername,
                ProjectRoleEnum.PROJECT_DIRECTOR.getRoleName(), savedProject.getName(), "PROJECT", savedProject.getId()
        ));

        return savedProject.getId();
    }

    /*--------- Helper copy create fields ----------*/
    // <<< THAY ĐỔI: Phương thức này bây giờ nhận payload >>>
    private void copyCreateFieldsFromPayload(ProjectDTO.CreateProjectPayload src, ProjectEntity projectEntity) {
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
                throw new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Không tìm thấy bộ phận với ID: " + src.departmentsId());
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

    @Transactional
    @Override
    public void updateProject(Integer id, ProjectDTO.UpdateProjectRequest dto) {
        ProjectEntity projectUpdate = projectRepo.findByIdAndIsDeletedFalse(id);

        String actorUsername = CommonUtils.getCurrentUserName();
        String oldName = projectUpdate.getName(); // Lưu lại tên cũ để dùng cho event

        // 2. <<< LOGIC MỚI: Thông báo khi thay đổi Bộ phận >>>
        Integer oldDepartmentId = projectUpdate.getDepartments() != null ? projectUpdate.getDepartments().getId() : null;
        if (dto.departmentsId() != null && !dto.departmentsId().equals(oldDepartmentId)) {
            eventPublisher.publishEvent(new DepartmentAssignedToProjectEvent(this, id, dto.departmentsId(), actorUsername));
        }

        // 3. <<< LOGIC MỚI: Thông báo khi thay đổi Công ty >>>
        Integer oldCompanyId = projectUpdate.getCompanies() != null ? projectUpdate.getCompanies().getId() : null;
        if (dto.companiesId() != null && !dto.companiesId().equals(oldCompanyId)) {
            eventPublisher.publishEvent(new CompanyAssignedToProjectEvent(this, id, dto.companiesId(), actorUsername));
        }



        // --- LOGIC CẬP NHẬT VÀ LƯU LỊCH SỬ ---
        ObjectNode oldSnap = CommonUtils.toProjectSnapshot(projectUpdate);
        ArrayNode newHistory = CommonUtils.appendHistory(projectUpdate.getHistory(), oldSnap);
        projectUpdate.setHistory(newHistory);

        copyUpdateFields(dto, projectUpdate);
        projectUpdate.setUpdatedAt(LocalDateTime.now());
        projectUpdate.setUpdatedBy(CommonUtils.getCurrentUserName());

        ProjectEntity savedProject = projectRepo.save(projectUpdate);

        // --- PHÁT CÁC SỰ KIỆN SAU KHI LƯU ---
        eventPublisher.publishEvent(new ProjectUpdatedEvent(
                this, savedProject.getId(), oldName, savedProject.getName(), savedProject.getType(), null
        ));

        eventPublisher.publishEvent(new ProjectInfoUpdatedEvent(
                this, savedProject.getId(), actorUsername
        ));

        eventPublisher.publishEvent(new ProjectCreatedEvent(
                this,
                savedProject.getId(),
                savedProject.getName(),
                savedProject.getType()
        ));
    }

    @Transactional(noRollbackFor = ApprovalPendingException.class)
    @Override
    public void disableProject(Integer id) {
        // Tìm dự án theo ID, đảm bảo dự án chưa bị xóa.
        ProjectEntity project = projectRepo.findByIdAndIsDeletedFalse(id);
        if (project == null) {
            throw new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Không tìm thấy dự án id: " + id);
        }

        // Vô hiệu hóa dự án chính và các dự án con
        disableProjectAndChildrenRecursively(id);

        // Tìm và vô hiệu hóa tất cả các quyền truy cập đang hoạt động của dự án này.
        var permissions = projectPermissionRepo.findByProjects_IdAndIsDeletedFalse(id);

        for (ProjectPermissionEntity permission : permissions) {
            permission.setIsDeleted(true);
            permission.setUpdatedAt(java.time.Instant.now());
            permission.setUpdatedBy(CommonUtils.getCurrentUserName());
        }
        if (!permissions.isEmpty()) {
            projectPermissionRepo.saveAll(permissions);
        }
    }

    private void disableProjectAndChildrenRecursively(Integer projectId) {
        // Vô hiệu hóa dự án cha
        ProjectEntity project = projectRepo.findByIdAndIsDeletedFalse(projectId);
        if (project != null) {
            project.setIsDeleted(true);
            project.setUpdatedAt(LocalDateTime.now());
            project.setUpdatedBy(CommonUtils.getCurrentUserName());
            projectRepo.save(project);

            // Vô hiệu hóa các quyền liên quan đến dự án này
            var permissions = projectPermissionRepo.findByProjects_IdAndIsDeletedFalse(projectId);
            for (ProjectPermissionEntity permission : permissions) {
                permission.setIsDeleted(true);
                permission.setUpdatedAt(java.time.Instant.now());
                permission.setUpdatedBy(CommonUtils.getCurrentUserName());
            }
            if (!permissions.isEmpty()) {
                projectPermissionRepo.saveAll(permissions);
            }

            // Tìm và đệ quy vô hiệu hóa các dự án con
            List<ProjectEntity> childProjects = projectRepo.findByParent_IdAndIsDeletedFalse(projectId);
            for (ProjectEntity child : childProjects) {
                disableProjectAndChildrenRecursively(child.getId());
            }
        }
    }

    @Override
    public void restoreProject(Integer id) {
        // Tìm dự án theo ID, ngay cả khi nó đã được đánh dấu là đã xóa.
        ProjectEntity project = projectRepo.findById(id)
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Không tìm thấy dự án id: " + id));

        // Kiểm tra xem dự án có thực sự bị xóa không.
        if (!Boolean.TRUE.equals(project.getIsDeleted())) {
            throw new APIException(ErrorEnum.BAD_REQUEST, "Dự án này không bị vô hiệu hoá.");
        }

        // Đánh dấu dự án là chưa bị xóa.
        project.setIsDeleted(false);
        project.setUpdatedAt(LocalDateTime.now());
        project.setUpdatedBy(CommonUtils.getCurrentUserName());
        projectRepo.save(project);

        // Tìm và khôi phục tất cả các quyền truy cập đã bị vô hiệu hóa của dự án này.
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
        // Tìm dự án theo ID, đảm bảo dự án chưa bị xóa.
        ProjectEntity project = projectRepo.findByIdAndIsDeletedFalse(id);
        if (project == null) {
            throw new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Không tìm thấy dự án id: " + id);
        }

        // Tìm quản lý dự án cho dự án hiện tại.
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

        // Tạo DTO cho bộ phận của dự án, nếu có.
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

        // Lấy tên công ty, nếu có.
        String companyNameStr = project.getCompanies() != null ? project.getCompanies().getName() : null;

        // Lấy và ánh xạ các dự án con một cách đệ quy.
        List<ProjectDTO.ProjectHierarchyItem> childProjectItems = getChildProjectsRecursive(id);

        // Tạo và trả về DTO chi tiết cuối cùng bao gồm các dự án con.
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
                childProjectItems,
                project.getStatus(),
                project.getCompletionPercentage()
        );
    }

    private List<ProjectDTO.ProjectHierarchyItem> getChildProjectsRecursive(Integer parentId) {
        List<ProjectEntity> childEntities = projectRepo.findByParent_IdAndIsDeletedFalse(parentId);
        if (childEntities == null || childEntities.isEmpty()) {
            return new ArrayList<>();
        }

        List<Integer> childProjectIds = childEntities.stream().map(ProjectEntity::getId).toList();

        // Lấy thông tin quản lý cho tất cả các dự án con trong một truy vấn.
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
                        null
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
                    getChildProjectsRecursive(child.getId()),
                    child.getStatus(),
                    child.getCompletionPercentage()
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
        // 1. Xác định sắp xếp và phân trang
        Sort primarySort = Sort.by(Sort.Direction.ASC, "isDeleted");
        Sort secondarySort = Sort.by(StringUtils.hasText(sortBy) ? sortBy : "createdAt");
        secondarySort = "asc".equalsIgnoreCase(sortDir) ? secondarySort.ascending() : secondarySort.descending();
        Sort finalSort = primarySort.and(secondarySort);
        Pageable pageable = PageRequest.of(page, size, finalSort);

        // 2. Tạo Specification để lọc động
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

        // 3. Lấy dữ liệu đã phân trang từ repository
        Page<ProjectEntity> projectPage = projectRepo.findAll(spec, pageable);
        List<ProjectEntity> projects = projectPage.getContent();

        // 4. Lấy thông tin quản lý dự án (role "2") trong một truy vấn duy nhất
        List<Integer> projectIds = projects.stream().map(ProjectEntity::getId).toList();

        // Group permissions by project ID
        Map<Integer, List<ProjectPermissionEntity>> managersByProjectId = projectPermissionRepo
                .findProjectManagersForProjects(projectIds)
                .stream()
                .collect(Collectors.groupingBy(p -> p.getProjects().getId()));

        // 5. Ánh xạ từ thực thể sang DTO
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

                    // Lấy danh sách trưởng dự án cho project hiện tại từ map
                    List<UsersDTO.UserSearchItemDTO> projectManagerDTOs = managersByProjectId
                            .getOrDefault(project.getId(), Collections.emptyList())
                            .stream()
                            .map(permission -> {
                                UserEntity pmUser = permission.getUsers();
                                return new UsersDTO.UserSearchItemDTO(
                                        pmUser.getId(),
                                        pmUser.getUsername(),
                                        CommonUtil.generateFullName(pmUser.getUserInfo()),
                                        pmUser.getAvatarUrl()
                                );
                            })
                            .collect(Collectors.toList());


                    // Lấy ID và tên của dự án cha nếu có
                    Integer parentId = project.getParent() != null ? project.getParent().getId() : null;
                    String parentName = project.getParent() != null ? project.getParent().getName() : null;

                    return new ProjectDTO.ProjectListItem(
                            project.getId(),
                            project.getName(),
                            project.getCode(),
                            project.getType(),
                            departmentDTO,
                            companyNameStr,
                            projectManagerDTOs, // <<< THAY ĐỔI TẠI ĐÂY
                            project.getStartDate(),
                            project.getEndDate(),
                            project.getIsDeleted(),
                            parentId,
                            parentName,
                            project.getStatus(),
                            project.getCompletionPercentage()
                    );
                }).collect(Collectors.toList());

        // 6. Xây dựng đối tượng phản hồi đã phân trang cuối cùng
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
        // 1. Kiểm tra xem bộ phận có tồn tại không
        if (!departmentRepo.existsById(departmentId)) {
            throw new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Không tìm thấy bộ phận với ID: " + departmentId);
        }

        // 2. Xác định sắp xếp và phân trang
        Sort primarySort = Sort.by(Sort.Direction.ASC, "isDeleted");
        Sort secondarySort = Sort.by(StringUtils.hasText(sortBy) ? sortBy : "createdAt");
        secondarySort = "asc".equalsIgnoreCase(sortDir) ? secondarySort.ascending() : secondarySort.descending();
        Sort finalSort = primarySort.and(secondarySort);
        Pageable pageable = PageRequest.of(page, size, finalSort);

        // 3. Tạo Specification để lọc theo bộ phận và tên tìm kiếm
        Specification<ProjectEntity> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("departments").get("id"), departmentId));

            // Thêm logic lọc theo tên tìm kiếm
            if (StringUtils.hasText(searchName)) {
                String likePattern = "%" + searchName.toLowerCase() + "%";
                Predicate namePredicate = cb.like(cb.lower(root.get("name")), likePattern);
                Predicate codePredicate = cb.like(cb.lower(root.get("code")), likePattern);
                predicates.add(cb.or(namePredicate, codePredicate));
            }

            query.distinct(true);
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        // 4. Lấy dữ liệu đã phân trang
        Page<ProjectEntity> projectPage = projectRepo.findAll(spec, pageable);
        List<ProjectEntity> projects = projectPage.getContent();

        // 5. Lấy thông tin quản lý dự án (role "2") trong một truy vấn duy nhất
        List<Integer> projectIds = projects.stream().map(ProjectEntity::getId).toList();
        Map<Integer, List<ProjectPermissionEntity>> managersByProjectId = projectPermissionRepo
                .findProjectManagersForProjects(projectIds)
                .stream()
                .collect(Collectors.groupingBy(p -> p.getProjects().getId()));

        // 6. Ánh xạ từ thực thể sang DTO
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

                    List<UsersDTO.UserSearchItemDTO> projectManagerDTOs = managersByProjectId
                            .getOrDefault(project.getId(), Collections.emptyList())
                            .stream()
                            .map(permission -> {
                                UserEntity pmUser = permission.getUsers();
                                return new UsersDTO.UserSearchItemDTO(
                                        pmUser.getId(),
                                        pmUser.getUsername(),
                                        CommonUtil.generateFullName(pmUser.getUserInfo()),
                                        pmUser.getAvatarUrl()
                                );
                            })
                            .collect(Collectors.toList());

                    // Lấy ID và tên của dự án cha nếu có
                    Integer parentId = project.getParent() != null ? project.getParent().getId() : null;
                    String parentName = project.getParent() != null ? project.getParent().getName() : null;

                    return new ProjectDTO.ProjectListItem(
                            project.getId(),
                            project.getName(),
                            project.getCode(),
                            project.getType(),
                            departmentDTO,
                            companyNameStr,
                            projectManagerDTOs,
                            project.getStartDate(),
                            project.getEndDate(),
                            project.getIsDeleted(),
                            parentId,
                            parentName,
                            project.getStatus(),
                            project.getCompletionPercentage()
                    );
                }).collect(Collectors.toList());

        // 7. Xây dựng đối tượng phản hồi đã phân trang cuối cùng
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
        // 1. Kiểm tra xem công ty có tồn tại không
        if (!companyRepo.existsById(companyId)) {
            throw new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Không tìm thấy công ty với ID: " + companyId);
        }

        // 2. Xác định sắp xếp và phân trang
        Sort primarySort = Sort.by(Sort.Direction.ASC, "isDeleted");
        Sort secondarySort = Sort.by(StringUtils.hasText(sortBy) ? sortBy : "createdAt");
        secondarySort = "asc".equalsIgnoreCase(sortDir) ? secondarySort.ascending() : secondarySort.descending();
        Sort finalSort = primarySort.and(secondarySort);
        Pageable pageable = PageRequest.of(page, size, finalSort);

        // 3. Tạo Specification để lọc theo công ty và tên tìm kiếm
        Specification<ProjectEntity> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("companies").get("id"), companyId));

            // Thêm logic lọc theo tên tìm kiếm
            if (StringUtils.hasText(searchName)) {
                String likePattern = "%" + searchName.toLowerCase() + "%";
                Predicate namePredicate = cb.like(cb.lower(root.get("name")), likePattern);
                Predicate codePredicate = cb.like(cb.lower(root.get("code")), likePattern);
                predicates.add(cb.or(namePredicate, codePredicate));
            }

            query.distinct(true);
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        // 4. Lấy dữ liệu đã phân trang
        Page<ProjectEntity> projectPage = projectRepo.findAll(spec, pageable);
        List<ProjectEntity> projects = projectPage.getContent();

        // 5. Lấy thông tin quản lý dự án (role "2") trong một truy vấn duy nhất
        List<Integer> projectIds = projects.stream().map(ProjectEntity::getId).toList();
        Map<Integer, List<ProjectPermissionEntity>> managersByProjectId = projectPermissionRepo
                .findProjectManagersForProjects(projectIds)
                .stream()
                .collect(Collectors.groupingBy(p -> p.getProjects().getId()));

        // 6. Ánh xạ từ thực thể sang DTO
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

                    List<UsersDTO.UserSearchItemDTO> projectManagerDTOs = managersByProjectId
                            .getOrDefault(project.getId(), Collections.emptyList())
                            .stream()
                            .map(permission -> {
                                UserEntity pmUser = permission.getUsers();
                                return new UsersDTO.UserSearchItemDTO(
                                        pmUser.getId(),
                                        pmUser.getUsername(),
                                        CommonUtil.generateFullName(pmUser.getUserInfo()),
                                        pmUser.getAvatarUrl()
                                );
                            })
                            .collect(Collectors.toList());

                    // Lấy ID và tên của dự án cha nếu có
                    Integer parentId = project.getParent() != null ? project.getParent().getId() : null;
                    String parentName = project.getParent() != null ? project.getParent().getName() : null;

                    return new ProjectDTO.ProjectListItem(
                            project.getId(),
                            project.getName(),
                            project.getCode(),
                            project.getType(),
                            departmentDTO,
                            companyNameStr,
                            projectManagerDTOs,
                            project.getStartDate(),
                            project.getEndDate(),
                            project.getIsDeleted(),
                            parentId,
                            parentName,
                            project.getStatus(),
                            project.getCompletionPercentage()
                    );
                }).collect(Collectors.toList());

        // 7. Xây dựng đối tượng phản hồi đã phân trang cuối cùng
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
    public PaginatedResponse<ProjectDTO.ProjectListOfCurrentUserResponse> getProjectsByCurrentUser(
            String searchName,
            String sortBy,
            String sortDir,
            int page,
            int size
    ) {
        // 1. Lấy ID của người dùng hiện tại
        String username = CommonUtils.getCurrentUserName();
        if (!StringUtils.hasText(username)) {
            throw new APIException(ErrorEnum.UNAUTHORIZED, "Không thể xác thực người dùng.");
        }
        UserEntity currentUser = userRepo.findByUsername(username)
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Không tìm thấy người dùng: " + username));
        Integer currentUserId = currentUser.getId();

        // 2. Lấy danh sách ID các dự án mà người dùng là thành viên
        List<Integer> projectIds = projectPermissionRepo.findByUsers_IdAndIsDeletedFalse(currentUserId)
                .stream()
                .map(p -> p.getProjects().getId())
                .distinct()
                .toList();

        // Nếu người dùng không tham gia dự án nào, trả về danh sách rỗng
        if (projectIds.isEmpty()) {
            ProjectDTO.ProjectListOfCurrentUserResponse listResponse = new ProjectDTO.ProjectListOfCurrentUserResponse(new ArrayList<>());
            return new PaginatedResponse<>(List.of(listResponse), page, size, 0, 0);
        }

        // 3. Xác định sắp xếp và phân trang
        Sort primarySort = Sort.by(Sort.Direction.ASC, "isDeleted");
        Sort secondarySort = Sort.by(StringUtils.hasText(sortBy) ? sortBy : "name");
        secondarySort = "asc".equalsIgnoreCase(sortDir) ? secondarySort.ascending() : secondarySort.descending();
        Sort finalSort = primarySort.and(secondarySort);
        Pageable pageable = PageRequest.of(page, size, finalSort);

        // 4. Tạo Specification để lọc
        Specification<ProjectEntity> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(root.get("id").in(projectIds));

            // Thêm logic lọc theo tên tìm kiếm
            if (StringUtils.hasText(searchName)) {
                String likePattern = "%" + searchName.toLowerCase() + "%";
                Predicate namePredicate = cb.like(cb.lower(root.get("name")), likePattern);
                Predicate codePredicate = cb.like(cb.lower(root.get("code")), likePattern);
                predicates.add(cb.or(namePredicate, codePredicate));
            }

            query.distinct(true);
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        // 5. Lấy dữ liệu đã phân trang
        Page<ProjectEntity> projectPage = projectRepo.findAll(spec, pageable);
        List<ProjectEntity> projects = projectPage.getContent();
        List<Integer> pIdsOnPage = projects.stream().map(ProjectEntity::getId).toList();

        // 6. Lấy thông tin quản lý dự án và số lượng task trong các truy vấn tối ưu
        Map<Integer, List<ProjectPermissionEntity>> managersByProjectId = new HashMap<>();
        Map<Integer, Long> projectToTaskCountMap = new HashMap<>();

        if (!pIdsOnPage.isEmpty()) {
            // Lấy user với role 0
            managersByProjectId = projectPermissionRepo
                    .findProjectManagersForProjects(pIdsOnPage)
                    .stream()
                    .collect(Collectors.groupingBy(p -> p.getProjects().getId()));

            // Lấy số lượng task
            List<Integer> activeStatuses = List.of(
                    TaskEnum.Status.ASSIGNED.getCode(),
                    TaskEnum.Status.IN_PROGRESS.getCode(),
                    TaskEnum.Status.BEHIND_SCHEDULE.getCode()
            );
            List<Object[]> taskCountsRaw = taskRepo.countActiveTasksForUserByProject(currentUserId, pIdsOnPage, activeStatuses);
            projectToTaskCountMap = taskCountsRaw.stream()
                    .collect(Collectors.toMap(row -> (Integer) row[0], row -> (Long) row[1]));
        }

        // 7. Ánh xạ từ thực thể sang DTO
        final Map<Integer, List<ProjectPermissionEntity>> finalManagersByProjectId = managersByProjectId;
        final Map<Integer, Long> finalProjectToTaskCountMap = projectToTaskCountMap;
        List<ProjectDTO.ProjectListOfCurrentUserItem> projectListItems = projects.stream()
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

                    List<UsersDTO.UserSearchItemDTO> projectManagerDTOs = finalManagersByProjectId
                            .getOrDefault(project.getId(), Collections.emptyList())
                            .stream()
                            .map(permission -> {
                                UserEntity pmUser = permission.getUsers();
                                return new UsersDTO.UserSearchItemDTO(
                                        pmUser.getId(),
                                        pmUser.getUsername(),
                                        CommonUtil.generateFullName(pmUser.getUserInfo()),
                                        pmUser.getAvatarUrl()
                                );
                            })
                            .collect(Collectors.toList());

                    // Lấy ID và tên của dự án cha nếu có
                    Integer parentId = project.getParent() != null ? project.getParent().getId() : null;
                    String parentName = project.getParent() != null ? project.getParent().getName() : null;

                    // Lấy số lượng task cho dự án này
                    long taskCount = finalProjectToTaskCountMap.getOrDefault(project.getId(), 0L);

                    // Lấy số lượng yêu cầu đang chờ xử lý cho người dùng hiện tại trong dự án này
                    long requestCount = approvalRepo.countByAssigneeIdAndStatusAndProject(currentUserId, 0, project.getId());

                    return new ProjectDTO.ProjectListOfCurrentUserItem(
                            project.getId(),
                            project.getName(),
                            project.getCode(),
                            project.getType(),
                            departmentDTO,
                            companyNameStr,
                            projectManagerDTOs,
                            project.getStartDate(),
                            project.getEndDate(),
                            project.getIsDeleted(),
                            parentId,
                            parentName,
                            taskCount,
                            requestCount,
                            project.getStatus(),
                            project.getCompletionPercentage()
                    );
                }).collect(Collectors.toList());

        // 8. Xây dựng đối tượng phản hồi đã phân trang cuối cùng
        ProjectDTO.ProjectListOfCurrentUserResponse listResponse = new ProjectDTO.ProjectListOfCurrentUserResponse(projectListItems);

        return new PaginatedResponse<>(
                List.of(listResponse),
                projectPage.getNumber(),
                projectPage.getSize(),
                projectPage.getTotalElements(),
                projectPage.getTotalPages()
        );
    }

    /*--------- Helper copy create fields ----------*/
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
                throw new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Không tìm thấy bộ phận với ID: " + src.departmentsId());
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
    /*--------- Helper copy update fields ----------*/
    private void copyUpdateFields(ProjectDTO.UpdateProjectRequest src, ProjectEntity projectEntity) {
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
        projectEntity.setStatus(src.status());
        projectEntity.setCompletionPercentage(src.completionPercentage());

        if (src.departmentsId() != null) {
            DepartmentEntity department = departmentRepo.findByIdAndIsDeletedFalse(src.departmentsId());
            if (department == null) {
                throw new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Không tìm thấy bộ phận với ID: " + src.departmentsId());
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

//    @Async
//    @EventListener(ApprovalExecutedEvent.class)
//    public void handleProjectApproval(ApprovalExecutedEvent event) {
//        ApprovalRequestEntity request = event.getRequest();
//        if (!"PROJECT".equals(request.getRequestType())) {
//            return;
//        }
//
//        ApprovalContext.start();
//        try {
//            ProjectDTO.CreateProjectRequest dto = objectMapper.treeToValue(
//                    request.getPayload(),
//                    ProjectDTO.CreateProjectRequest.class
//            );
//            this.createProject(dto);
//        } catch (Exception e) {
//            throw new APIException(ErrorEnum.INTERNAL_SERVER_ERROR, "Lỗi khi xử lý sự kiện phê duyệt dự án");
//        } finally {
//            ApprovalContext.end();
//        }
//    }

    @Transactional
    @Override
    public void assignEmployeeToProject(Integer projectId, ProjectDTO.AssignEmployeeRequest req) {
        // 1. Tìm dự án, đảm bảo dự án chưa bị xóa
        ProjectEntity project = projectRepo.findByIdAndIsDeletedFalse(projectId);
        if (project == null) {
            throw new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Không tìm thấy dự án id: " + projectId);
        }

        // 2. Tìm người dùng
        UserEntity user = userRepo.findById(req.userId())
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Không tìm thấy người dùng với ID: " + req.userId()));

        // 3. Tạo quyền mới
        ProjectPermissionEntity newPermission = new ProjectPermissionEntity();
        newPermission.setProjects(project);
        newPermission.setUsers(user);
        newPermission.setRole(req.role());
        newPermission.setDescription(req.description());
        newPermission.setIsDeleted(false);
        newPermission.setCreatedAt(java.time.Instant.now());
        newPermission.setCreatedBy(CommonUtils.getCurrentUserName());

        projectPermissionRepo.save(newPermission);
        eventPublisher.publishEvent(new ProjectMembershipChangedEvent(
                this, projectId, req.userId(), req.role(), CommonUtils.getCurrentUserName(),
                ProjectMembershipChangedEvent.ChangeType.ADDED
        ));

        if (String.valueOf(ProjectRoleEnum.PROJECT_DIRECTOR.getCode()).equals(req.role())) {
            eventPublisher.publishEvent(new UserPromotedEvent(
                    this, req.userId(), CommonUtils.getCurrentUserName(),
                    ProjectRoleEnum.PROJECT_DIRECTOR.getRoleName(), project.getName(), "PROJECT", projectId
            ));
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
        // 1. Kiểm tra xem dự án có tồn tại không
        if (!projectRepo.existsById(projectId)) {
            throw new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Không tìm thấy dự án với ID: " + projectId);
        }

        // 2. Xác định sắp xếp và phân trang
        String sortField = "userName".equals(sortBy) ? "users.username" : "role";
        Sort sort = Sort.by(sortField);
        sort = "asc".equalsIgnoreCase(sortDir) ? sort.ascending() : sort.descending();
        Pageable pageable = PageRequest.of(page, size, sort);

        // 3. Tạo Specification để lọc động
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

        // 4. Lấy dữ liệu đã phân trang
        Page<ProjectPermissionEntity> permissionPage = projectPermissionRepo.findAll(spec, pageable);

        // 5. Ánh xạ từ thực thể sang DTO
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

        // 6. Xây dựng đối tượng phản hồi đã phân trang cuối cùng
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
        // 1. Tìm quyền đang hoạt động cho dự án và người dùng đã cho.
        ProjectPermissionEntity permission = projectPermissionRepo.findAll().stream()
                .filter(p -> p.getProjects().getId().equals(projectId)
                        && p.getUsers().getId().equals(userId)
                        && !Boolean.TRUE.equals(p.getIsDeleted()))
                .findFirst()
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND,
                        "Không tìm thấy nhân viên với ID " + userId + " trong dự án ID " + projectId));

//        // 2. Ngăn chặn việc xóa Quản lý dự án.
//        if ("Project Manager".equalsIgnoreCase(permission.getRole())) {
//            throw new APIException(ErrorEnum.BAD_REQUEST,
//                    "Không thể xoá Quản lý dự án. Vui lòng thay đổi Quản lý dự án trước.");
//        }

        // 3. Xóa mềm quyền.
        permission.setIsDeleted(true);
        permission.setUpdatedAt(java.time.Instant.now());
        permission.setUpdatedBy(CommonUtils.getCurrentUserName());
        projectPermissionRepo.save(permission);
        eventPublisher.publishEvent(new ProjectMembershipChangedEvent(
                this, projectId, userId, null, CommonUtils.getCurrentUserName(),
                ProjectMembershipChangedEvent.ChangeType.REMOVED
        ));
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
    @Transactional
    public void updateEmployeeRoleInProject(Integer projectId, Integer userId, String roleUpdate) {
        // 1. Tìm quyền đang hoạt động cho dự án và người dùng đã cho.
        ProjectPermissionEntity permission = projectPermissionRepo.findAll().stream()
                .filter(p -> p.getProjects().getId().equals(projectId)
                        && p.getUsers().getId().equals(userId)
                        && !Boolean.TRUE.equals(p.getIsDeleted()))
                .findFirst()
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND,
                        "Không tìm thấy nhân viên với ID " + userId + " trong dự án ID " + projectId));
        // 2. Cập nhật vai trò của nhân viên
        permission.setRole(roleUpdate);
        permission.setUpdatedAt(java.time.Instant.now());
        permission.setUpdatedBy(CommonUtils.getCurrentUserName());
        projectPermissionRepo.save(permission);
        eventPublisher.publishEvent(new ProjectMembershipChangedEvent(
                this, projectId, userId, roleUpdate, CommonUtils.getCurrentUserName(),
                ProjectMembershipChangedEvent.ChangeType.ROLE_UPDATED
        ));
        if (String.valueOf(ProjectRoleEnum.PROJECT_DIRECTOR.getCode()).equals(roleUpdate)) {
            ProjectEntity project = projectRepo.findById(projectId).orElse(null);
            if (project != null) {
                eventPublisher.publishEvent(new UserPromotedEvent(
                        this, userId, CommonUtils.getCurrentUserName(),
                        ProjectRoleEnum.PROJECT_DIRECTOR.getRoleName(), project.getName(), "PROJECT", projectId
                ));
            }
        }
    }

    @Override
    public ProjectDTO.UserTotalTaskCountDTO countTotalActiveTasksForCurrentUser() {
        // 1. Lấy thông tin người dùng hiện tại
        String username = CommonUtils.getCurrentUserName();
        if (!StringUtils.hasText(username)) {
            throw new APIException(ErrorEnum.UNAUTHORIZED, "Không thể xác thực người dùng.");
        }
        UserEntity currentUser = userRepo.findByUsername(username)
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Không tìm thấy người dùng: " + username));
        Integer currentUserId = currentUser.getId();

        // 2. Định nghĩa các trạng thái task cần đếm
        List<Integer> statusesToCount = List.of(0, 1, 4);

        // 3. Gọi repository để đếm số lượng task
        long taskCount = taskRepo.countTasksForUserByStatuses(currentUserId, statusesToCount);

        // 4. Trả về DTO
        return new ProjectDTO.UserTotalTaskCountDTO(taskCount);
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