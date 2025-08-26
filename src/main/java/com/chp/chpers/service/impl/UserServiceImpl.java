package com.chp.chpers.service.impl;

import com.chp.chpers.common.constant.*;
import com.chp.chpers.common.event.notification.ApprovalRequestCreatedEvent;
import com.chp.chpers.common.event.user.UserProfileUpdatedEvent;
import com.chp.chpers.common.exception.APIException;
import com.chp.chpers.common.exception.ApprovalPendingException;
import com.chp.chpers.common.util.CommonUtil;
import com.chp.chpers.config.approval.RequiresApproval;
import com.chp.chpers.config.security.authz.OwnerPermissionChecker;
import com.chp.chpers.dto.FilterOptionsDTO;
import com.chp.chpers.dto.UserSearchRequestDTO;
import com.chp.chpers.dto.UsersDTO;
import com.chp.chpers.entity.*;
import com.chp.chpers.model.PaginatedResponse;
import com.chp.chpers.repository.*;
import com.chp.chpers.service.UserService;
import com.chp.chpers.util.CommonUtils;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import jakarta.persistence.criteria.*;
import org.springframework.transaction.annotation.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final EmployeeContractRepository employeeContractRepository;
    private final CertificateRepository certificateRepository;
    private final ProjectParticipationRepository projectParticipationRepository;
    private final ProjectCategoryRepository projectCategoryRepository;
    private final CompanyCategoryRepository companyCategoryRepository;
    private final SkillRepository skillRepository;
    private final CertificateTagRepository tagRepository;
    private final ProjectPermissionRepository projectPermissionRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final ApprovalRequestRepository approvalRepo;
    private final PermissionRepository permissionRepo;
    private final OwnerPermissionChecker ownerPerm;

    @Override
    @Transactional(readOnly = true)
    public UsersDTO.UnverifiedCountDTO getUnverifiedCounts(Integer userId) {
        UserEntity user = userRepository.findByIdWithUserInfo(userId)
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Không tìm thấy người dùng với ID " + userId));

        Object[] queryResult = userRepository.countAllUnverifiedEntitiesByUserId(userId);

        boolean isProfileVerified = Optional.ofNullable(user.getUserInfo())
                .map(UserInfoEntity::getVerificationStatus)
                .map(status -> status == VerificationStatusEnum.VERIFIED)
                .orElse(false);

        if (queryResult == null || queryResult.length == 0) {
            return new UsersDTO.UnverifiedCountDTO(0, 0, 0, 0, isProfileVerified);
        }

        Object[] counts = (Object[]) queryResult[0];

        return new UsersDTO.UnverifiedCountDTO(
                ((Number) counts[0]).longValue(),
                ((Number) counts[1]).longValue(),
                ((Number) counts[2]).longValue(),
                ((Number) counts[3]).longValue(),
                isProfileVerified
        );
    }



    @Override
    public PaginatedResponse<UsersDTO.UserListDTO> searchUsersUnified(
            String searchTerm,
            String searchBy,
            int page,
            int size,
            String sortBy,
            String sortDir,
            Integer roleId,
            Integer departmentId,
            Integer companyId
    ) {

        Sort sort = Sort.by(StringUtils.hasText(sortBy) ? sortBy : "username");
        sort = "asc".equalsIgnoreCase(sortDir) ? sort.ascending() : sort.descending();
        Pageable pageable = PageRequest.of(page, size, sort);

        Specification<UserEntity> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            // Luôn chỉ lấy user chưa bị xóa
            predicates.add(cb.equal(root.get("isDeleted"), false));

            // --- Tích hợp Filter bằng ID ---
            if (roleId != null) {
                Join<UserEntity, RoleEntity> roleJoin = root.join("roles", JoinType.LEFT);
                predicates.add(cb.equal(roleJoin.get("id"), roleId));
            }
            if (departmentId != null) {
                predicates.add(cb.equal(root.get("department").get("id"), departmentId));
            }
            if (companyId != null) {
                Join<UserEntity, EmployeeContractEntity> contractJoin = root.join("employeeContracts", JoinType.LEFT);
                Join<EmployeeContractEntity, CompanyEntity> companyJoin = contractJoin.join("company", JoinType.LEFT);
                predicates.add(cb.equal(companyJoin.get("id"), companyId));
                predicates.add(cb.isFalse(contractJoin.get("isDeleted")));
                predicates.add(cb.lessThanOrEqualTo(contractJoin.get("effectiveDate"), LocalDate.now()));
                predicates.add(cb.or(
                        cb.isNull(contractJoin.get("expiryDate")),
                        cb.greaterThanOrEqualTo(contractJoin.get("expiryDate"), LocalDate.now())
                ));
            }

            if (StringUtils.hasText(searchTerm)) {
                String likePattern = "%" + searchTerm.toLowerCase() + "%";

                switch (searchBy.toLowerCase()) {
                    case "username":
                        predicates.add(cb.like(cb.lower(root.get("username")), likePattern));
                        break;

                    case "email":
                        predicates.add(cb.like(cb.lower(root.get("email")), likePattern));
                        break;

                    case "fullname":
                        Join<UserEntity, UserInfoEntity> userInfoJoin = root.join("userInfo", JoinType.LEFT);
                        Predicate firstNamePredicate = cb.like(cb.lower(userInfoJoin.get("firstName")), likePattern);
                        Predicate lastNamePredicate = cb.like(cb.lower(userInfoJoin.get("lastName")), likePattern);
                        predicates.add(cb.or(firstNamePredicate, lastNamePredicate));
                        break;

                    case "role":
                        Join<UserEntity, RoleEntity> roleJoin = root.join("roles", JoinType.LEFT);
                        predicates.add(cb.like(cb.lower(roleJoin.get("name")), likePattern));
                        break;

                    case "department":
                        Join<UserEntity, DepartmentEntity> deptJoin = root.join("department", JoinType.LEFT);
                        predicates.add(cb.like(cb.lower(deptJoin.get("name")), likePattern));
                        break;

                    case "company":
                        Join<UserEntity, CompanyEntity> companyJoin = root.join("directedCompanies", JoinType.LEFT);
                        predicates.add(cb.like(cb.lower(companyJoin.get("name")), likePattern));
                        break;

                    case "all":
                    default:
                        Join<UserEntity, UserInfoEntity> allUserInfoJoin = root.join("userInfo", JoinType.LEFT);
                        Join<UserEntity, RoleEntity> allRoleJoin = root.join("roles", JoinType.LEFT);
                        Join<UserEntity, DepartmentEntity> allDeptJoin = root.join("department", JoinType.LEFT);
                        Join<UserEntity, CompanyEntity> allCompanyJoin = root.join("directedCompanies", JoinType.LEFT);

                        Predicate usernamePred = cb.like(cb.lower(root.get("username")), likePattern);
                        Predicate emailPred = cb.like(cb.lower(root.get("email")), likePattern);
                        Predicate firstNamePred = cb.like(cb.lower(allUserInfoJoin.get("firstName")), likePattern);
                        Predicate lastNamePred = cb.like(cb.lower(allUserInfoJoin.get("lastName")), likePattern);
                        Predicate rolePred = cb.like(cb.lower(allRoleJoin.get("name")), likePattern);
                        Predicate deptPred = cb.like(cb.lower(allDeptJoin.get("name")), likePattern);
                        Predicate companyPred = cb.like(cb.lower(allCompanyJoin.get("name")), likePattern);

                        predicates.add(cb.or(usernamePred, emailPred, firstNamePred, lastNamePred,
                                rolePred, deptPred, companyPred));
                        break;
                }
            }

            query.distinct(true);

            return cb.and(predicates.toArray(new Predicate[0]));
        };

        Page<UserEntity> userPage = userRepository.findAll(spec, pageable);

        List<UsersDTO.UserListDTO> userList = userPage.getContent().stream()
                .map(user -> {
                    String fullName = CommonUtil.generateFullName(user.getUserInfo());

                    String deptName = (user.getDepartment() != null)
                            ? user.getDepartment().getName()
                            : "";

                    String companies = (user.getEmployeeContracts() != null && !user.getEmployeeContracts().isEmpty())
                            ? user.getEmployeeContracts().stream()
                            .filter(c -> c != null && Boolean.FALSE.equals(c.getIsDeleted()))
                            .filter(c -> c.getEffectiveDate() != null && !c.getEffectiveDate().isAfter(LocalDate.now()))
                            .filter(c -> c.getExpiryDate() == null || !c.getExpiryDate().isBefore(LocalDate.now()))
                            .map(c -> c.getCompany().getName())
                            .filter(Objects::nonNull)
                            .distinct()
                            .collect(Collectors.joining(", "))
                            : "";

                    String roleNames = (user.getRoles() != null && !user.getRoles().isEmpty())
                            ? user.getRoles().stream()
                            .filter(Objects::nonNull)
                            .map(RoleEntity::getName)
                            .filter(Objects::nonNull)
                            .collect(Collectors.joining(", "))
                            : "";

                    return new UsersDTO.UserListDTO(
                            user.getId(),
                            user.getUsername(),
                            fullName,
                            user.getEmail(),
                            deptName,
                            companies,
                            roleNames,
                            user.getAvatarUrl(),
                            null
                    );
                })
                .collect(Collectors.toList());

        return new PaginatedResponse<>(
                userList,
                userPage.getNumber(),
                userPage.getSize(),
                userPage.getTotalElements(),
                userPage.getTotalPages()
        );
    }


    @Override
    public UsersDTO.UserDTO getUserDetail(Integer userId) {
        UserEntity user = userRepository.findById(userId)
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Không tìm thấy người dùng với ID " + userId));

        UserInfoEntity info = user.getUserInfo();
        UsersDTO.UserInfoDTO infoDto = new UsersDTO.UserInfoDTO(
                info != null ? info.getId() : null,
                info != null ? info.getFirstName() : null,
                info != null ? info.getLastName() : null,
                info != null ? info.getAddress() : null,
                info != null ? info.getPhone() : null,
                info != null ? info.getDateOfBirth() : null,
                info != null ? info.getIdentification() : null,
                info != null ? info.getIdentificationIssueDate() : null,
                info != null ? info.getIdentificationIssuePlace() : null,
                info != null ? info.getIdentificationExpiryDate() : null,
                info != null ? info.getInsuranceId() : null,
                info != null ? info.getTaxId() : null,
                info != null ? info.getGender() : null,
                info != null ? info.getUpdatedAt() : null,
                info != null ? info.getUpdatedBy() : null,
                info != null ? info.getVerificationStatus() : null,
                info != null ? info.getVerifiedBy() : null,
                info != null ? info.getVerifiedAt() : null,
                info != null ? info.getVerificationNotes() : null
        );

        // --- BẮT ĐẦU LOGIC TỐI ƯU HÓA ---

        // 1. Xử lý vai trò trong phòng ban
        UsersDTO.DepartmentRoleDTO departmentRole = null;
        if (user.getDepartment() != null) {
            boolean isHead = user.getHeadedDepartments() != null &&
                    user.getHeadedDepartments().stream()
                            .anyMatch(d -> d.getId().equals(user.getDepartment().getId()));
            departmentRole = new UsersDTO.DepartmentRoleDTO(
                    user.getDepartment().getId(),
                    user.getDepartment().getName(),
                    isHead
            );
        }

        // 2. Xử lý vai trò trong các công ty
        // Lấy danh sách ID các công ty mà user làm giám đốc
        Set<Integer> directedCompanyIds = user.getDirectedCompanies().stream()
                .map(CompanyEntity::getId)
                .collect(Collectors.toSet());

        // Lấy danh sách tất cả công ty user có hợp đồng còn hiệu lực
        List<UsersDTO.CompanyRoleDTO> companyRoles = employeeContractRepository.findByUser_IdAndIsDeletedFalse(userId).stream()
                .filter(c -> c.getEffectiveDate() != null && !c.getEffectiveDate().isAfter(LocalDate.now()))
                .filter(c -> c.getExpiryDate() == null || !c.getExpiryDate().isBefore(LocalDate.now()))
                .map(EmployeeContractEntity::getCompany)
                .distinct()
                .map(c -> new UsersDTO.CompanyRoleDTO(
                        c.getId(),
                        c.getName(),
                        directedCompanyIds.contains(c.getId()) // Kiểm tra xem có phải là giám đốc không
                ))
                .collect(Collectors.toList());

        // 3. Lấy vai trò quản lý dự án
        List<String> managerRoleCodes = Stream.of(
                ProjectRoleEnum.PROJECT_DIRECTOR,
                ProjectRoleEnum.TEAM_LEAD
        ).map(e -> String.valueOf(e.getCode())).collect(Collectors.toList());

        List<UsersDTO.ProjectRoleDTO> projectManagementRoles = projectPermissionRepository.findManagementRolesForUser(userId, managerRoleCodes)
                .stream()
                .map(p -> {
                    String roleName = "";
                    try {
                        Integer roleCode = Integer.parseInt(p.getRole());
                        ProjectRoleEnum roleEnum = ProjectRoleEnum.fromCode(roleCode);
                        if (roleEnum != null) {
                            roleName = roleEnum.getRoleName();
                        }
                    } catch (NumberFormatException e) {
                        // Bỏ qua nếu role không hợp lệ
                    }
                    return new UsersDTO.ProjectRoleDTO(
                            p.getProjects().getId(),
                            p.getProjects().getName(),
                            roleName
                    );
                })
                .filter(p -> !p.roleName().isEmpty())
                .collect(Collectors.toList());

        // 4. Tổng hợp tất cả vai trò vào DTO chính
        UsersDTO.OrganizationalRolesDTO organizationalRoles = new UsersDTO.OrganizationalRolesDTO(
                departmentRole,
                companyRoles,
                projectManagementRoles
        );

        // --- KẾT THÚC LOGIC TỐI ƯU HÓA ---

        return new UsersDTO.UserDTO(
                user.getId(),
                user.getUsername(),
                user.getEmail(),
                user.getAvatarUrl(),
                user.getRoles().stream().map(role -> new UsersDTO.RoleDTO(role.getName())).collect(Collectors.toSet()),
                infoDto,
                organizationalRoles
        );
    }


    @Override
    public PaginatedResponse<UsersDTO.UserListDTO> getUserList(
            Integer roleId,
            Integer departmentId,
            Integer companyId,
            String sortBy,
            String sortDir,
            int page,
            int size
    ) {
        // 1. Xây dựng Sort/Pageable
        Sort sort = Sort.by(StringUtils.hasText(sortBy) ? sortBy : "username");
        sort = "asc".equalsIgnoreCase(sortDir) ? sort.ascending() : sort.descending();
        Pageable pageable = PageRequest.of(page, size, sort);

        // 2. Xây dựng Specification để thực hiện filter ở tầng DB với ID
        Specification<UserEntity> spec = (root, query, criteriaBuilder) -> {
            List<Predicate> predicates = new ArrayList<>();

            // Luôn chỉ lấy user chưa bị xóa
            predicates.add(criteriaBuilder.equal(root.get("isDeleted"), false));

            // (A) Lọc theo roleId nếu parameter roleId được cung cấp
            if (roleId != null) {
                // Join với bảng roles và lọc theo ID role - tối ưu hơn nhiều
                Join<UserEntity, RoleEntity> roleJoin = root.join("roles", JoinType.LEFT);
                predicates.add(criteriaBuilder.equal(roleJoin.get("id"), roleId));
            }

            // (B) Lọc theo departmentId nếu parameter departmentId được cung cấp
            if (departmentId != null) {
                // So sánh trực tiếp với department.id - không cần join
                predicates.add(criteriaBuilder.equal(root.get("department").get("id"), departmentId));
            }

            // (C) Lọc theo companyId nếu parameter companyId được cung cấp
            if (companyId != null) {
                Join<UserEntity, EmployeeContractEntity> contractJoin = root.join("employeeContracts", JoinType.LEFT);
                Join<EmployeeContractEntity, CompanyEntity> companyJoin = contractJoin.join("company", JoinType.LEFT);
                predicates.add(criteriaBuilder.equal(companyJoin.get("id"), companyId));

                predicates.add(criteriaBuilder.isFalse(contractJoin.get("isDeleted")));
                predicates.add(criteriaBuilder.lessThanOrEqualTo(contractJoin.get("effectiveDate"), LocalDate.now()));
                predicates.add(criteriaBuilder.or(
                        criteriaBuilder.isNull(contractJoin.get("expiryDate")),
                        criteriaBuilder.greaterThanOrEqualTo(contractJoin.get("expiryDate"), LocalDate.now())
                ));
            }

            // Dùng distinct để tránh kết quả bị trùng lặp khi join với các bảng collection (ManyToMany)
            query.distinct(true);

            return criteriaBuilder.and(predicates.toArray(new Predicate[0]));
        };

        // 3. Lấy page từ repository bằng Specification
        Page<UserEntity> userPage = userRepository.findAll(spec, pageable);

        // 4. Lọc và chuyển sang DTO (logic map giữ nguyên)
        List<UsersDTO.UserListDTO> userList = userPage.getContent().stream()
                .map(user -> {
                    String fullName = CommonUtil.generateFullName(user.getUserInfo());

                    String deptName = (user.getDepartment() != null)
                            ? user.getDepartment().getName()
                            : "";

                    String companies = (user.getEmployeeContracts() != null && !user.getEmployeeContracts().isEmpty())
                            ? user.getEmployeeContracts().stream()
                            .filter(c -> c != null && Boolean.FALSE.equals(c.getIsDeleted()))
                            .filter(c -> c.getEffectiveDate() != null && !c.getEffectiveDate().isAfter(LocalDate.now()))
                            .filter(c -> c.getExpiryDate() == null || !c.getExpiryDate().isBefore(LocalDate.now()))
                            .map(c -> c.getCompany().getName())
                            .filter(Objects::nonNull)
                            .distinct() // Tránh trường hợp một người có nhiều hợp đồng với cùng 1 công ty
                            .collect(Collectors.joining(", "))
                            : "";

                    String roleNames = (user.getRoles() != null && !user.getRoles().isEmpty())
                            ? user.getRoles().stream()
                            .filter(Objects::nonNull)
                            .map(RoleEntity::getName)
                            .filter(Objects::nonNull)
                            .collect(Collectors.joining(", "))
                            : "";

                    return new UsersDTO.UserListDTO(
                            user.getId(),
                            user.getUsername(),
                            fullName,
                            user.getEmail(),
                            deptName,
                            companies,
                            roleNames,
                            user.getAvatarUrl(),
                            null
                    );
                })
                .collect(Collectors.toList());

        // 5. Trả về kết quả
        return new PaginatedResponse<>(
                userList,
                userPage.getNumber(),
                userPage.getSize(),
                userPage.getTotalElements(),
                userPage.getTotalPages()
        );
    }

    @Transactional
    @Override
    public void updateUser(Integer userId, UsersDTO.UserInfoDTO dto) {
        UserEntity user = userRepository.findById(userId)
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Không tìm thấy user ID " + userId));

        UserInfoEntity ui = user.getUserInfo();
        if (ui == null) throw new APIException(ErrorEnum.INVALID_REQUEST, "User chưa có UserInfo");

        ObjectNode snap = CommonUtils.toUserInfoSnapshot(ui);
        ArrayNode newHistory = CommonUtils.appendHistory(ui.getHistory(), snap);
        ui.setHistory(newHistory);

        ui.setFirstName(dto.firstName());
        ui.setLastName(dto.lastName());
        ui.setAddress(dto.address());
        ui.setPhone(dto.phone());
        ui.setDateOfBirth(dto.dateOfBirth());
        ui.setIdentification(dto.identification());
        ui.setIdentificationIssueDate(dto.identificationIssueDate());
        ui.setIdentificationIssuePlace(dto.identificationIssuePlace());
        ui.setIdentificationExpiryDate(dto.identificationExpiryDate());
        ui.setInsuranceId(dto.insuranceId());
        ui.setTaxId(dto.taxId());
        ui.setGender(dto.gender());
        ui.setUpdatedAt(LocalDateTime.now());
        ui.setUpdatedBy(CommonUtils.getCurrentUserName());

        // Kiểm tra xem người dùng hiện tại có quyền tự động duyệt cho người dùng này không
        if (ownerPerm.canAutoVerify(user, "USER")) {
            ui.setVerificationStatus(VerificationStatusEnum.VERIFIED);
            ui.setVerifiedAt(LocalDateTime.now());
            ui.setVerifiedBy(CommonUtils.getCurrentUserName());
            ui.setVerificationNotes("Auto-verified by authorized user.");
        } else {
            ui.setVerificationStatus(VerificationStatusEnum.PENDING);
            ui.setVerifiedAt(null);
            ui.setVerifiedBy(null);
            ui.setVerificationNotes(null);
        }

        userRepository.save(user);

        if (ui.getVerificationStatus() == VerificationStatusEnum.PENDING) {
            createVerificationRequestForProfile(user);
        }

        eventPublisher.publishEvent(new UserProfileUpdatedEvent(
                this,
                userId,
                CommonUtils.getCurrentUserName()
        ));
    }




        private void createVerificationRequestForProfile(UserEntity user) {
            Set<RoleEntity> approverRoles = permissionRepo.findRolesByPermission("USER", OpEnum.APPROVE);
            if (approverRoles.isEmpty()) {
                return;
            }

            ObjectNode payload = CommonUtils.MAPPER.createObjectNode();
            payload.put("entityType", "UserInfo");
            payload.put("entityId", user.getUserInfo().getId());

            String description = String.format("Xác minh thông tin cá nhân cho: %s",
                    user.getUsername());

            ApprovalRequestEntity request = ApprovalRequestEntity.builder()
                    .requestType("VERIFY_USER_INFO")
                    .description(description)
                    .status(0)
                    .payload(payload)
                    .payloadClassName(UserInfoEntity.class.getName())
                    .targetMethodName("verify")
                    .requesterId(CommonUtils.getCurrentUserId())
                    .requesterUsername(CommonUtils.getCurrentUserName())
                    .assigneeRoles(approverRoles)
                    .createdAt(LocalDateTime.now())
                    .updatedAt(LocalDateTime.now())
                    .history(CommonUtils.MAPPER.createArrayNode())
                    .build();

            ApprovalRequestEntity savedRequest = approvalRepo.save(request);
            eventPublisher.publishEvent(new ApprovalRequestCreatedEvent(this, savedRequest.getId()));
        }




    @Transactional(noRollbackFor = ApprovalPendingException.class)
    @Override
    @RequiresApproval(
            resourceCode = "USER",
            descriptionTemplate = "Yêu cầu cập nhật hợp đồng nhân viên",
            targetMethodName = "updateUserContract")
    public void updateUserContract(Integer userId, UsersDTO.EmployeeContractDTO employeeContractDTO) {
        UserEntity user = userRepository.findById(userId)
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Không tìm thấy người dùng với ID " + userId));

        EmployeeContractEntity contract = new EmployeeContractEntity();
        contract.setUser(user);
        contract.setContractNo(employeeContractDTO.contractNo());
        contract.setContractType(employeeContractDTO.contractType());

        contract.setEffectiveDate(employeeContractDTO.effectiveDate());
        contract.setExpiryDate(employeeContractDTO.expiryDate());
        contract.setFileUrl(employeeContractDTO.fileUrl());

        employeeContractRepository.save(contract);
    }

    @Override
    public FilterOptionsDTO.FilterOptionsResponse getFilterOptions() {
        List<String> allMajors = certificateRepository.findDistinctMajors();
        List<String> allRanks = certificateRepository.findDistinctRanks();
        List<FilterOptionsDTO.OptionItem<String>> allProjectRoles = projectParticipationRepository.findDistinctProjectRoles().stream()
                .map(role -> new FilterOptionsDTO.OptionItem<>(role, role)).collect(Collectors.toList());
        List<FilterOptionsDTO.OptionItem<String>> allProjectTypes = projectCategoryRepository.findDistinctProjectTypes().stream()
                .map(type -> new FilterOptionsDTO.OptionItem<>(type, type)).collect(Collectors.toList());
        List<FilterOptionsDTO.OptionItem<Integer>> allConstructionLevels = projectCategoryRepository.findDistinctConstructionLevels().stream()
                .map(level -> new FilterOptionsDTO.OptionItem<>(level, "Cấp " + level)).collect(Collectors.toList());
        List<FilterOptionsDTO.OptionItem<Integer>> allCompanies = companyCategoryRepository.findByIsDeletedFalse().stream()
                .map(c -> new FilterOptionsDTO.OptionItem<>(c.getId(), c.getCompanyName())).collect(Collectors.toList());
        List<FilterOptionsDTO.OptionItem<Integer>> allSkills = skillRepository.findAll(Sort.by("name")).stream()
                .map(s -> new FilterOptionsDTO.OptionItem<>(s.getId(), s.getName())).collect(Collectors.toList());
        List<FilterOptionsDTO.OptionItem<Integer>> allTags = tagRepository.findAll(Sort.by("name")).stream()
                .map(t -> new FilterOptionsDTO.OptionItem<>(t.getId(), t.getName())).collect(Collectors.toList());

        return new FilterOptionsDTO.FilterOptionsResponse(
                allMajors, allRanks, allProjectRoles, allProjectTypes, allConstructionLevels,
                allCompanies, allSkills, allTags
        );
    }

    @Override
    public PaginatedResponse<UsersDTO.UserListDTO> searchUsers(UserSearchRequestDTO.UserSearchRequest criteria) {
        Pageable pageable = PageRequest.of(criteria.page(), criteria.size(), Sort.by(Sort.Direction.fromString(criteria.sortDir()), criteria.sortBy()));

        Set<Integer> memberIdsInProject = new HashSet<>();
        if (criteria.projectId() != null) {
            memberIdsInProject.addAll(
                    projectPermissionRepository.findByUsers_IdAndIsDeletedFalse(criteria.projectId())
                            .stream()
                            .map(p -> p.getUsers().getId())
                            .collect(Collectors.toSet())
            );
        }

        Specification<UserEntity> spec = (root, query, cb) -> {
            query.distinct(true);
            List<Predicate> predicates = new ArrayList<>();

            // Lọc theo Skill
            if (criteria.skillIds() != null && !criteria.skillIds().isEmpty()) {
                // Sử dụng subquery để tránh ảnh hưởng đến các join khác và tối ưu
                Subquery<Integer> skillSubquery = query.subquery(Integer.class);
                Root<UserSkillEntity> skillRoot = skillSubquery.from(UserSkillEntity.class);
                skillSubquery.select(skillRoot.get("user").get("id"))
                        .where(
                                cb.equal(skillRoot.get("user").get("id"), root.get("id")),
                                skillRoot.get("skill").get("id").in(criteria.skillIds())
                        );
                predicates.add(cb.exists(skillSubquery));
            }

            // --- Lọc theo Bằng cấp & Chứng chỉ ---
            if (StringUtils.hasText(criteria.universityMajor()) || StringUtils.hasText(criteria.certificateMajor()) || StringUtils.hasText(criteria.certificateRank()) || criteria.certificateIsActive() != null || (criteria.tagIds() != null && !criteria.tagIds().isEmpty())) {
                Subquery<Integer> certSubquery = query.subquery(Integer.class);
                Root<CertificateEntity> certRoot = certSubquery.from(CertificateEntity.class);
                List<Predicate> certPredicates = new ArrayList<>();
                certPredicates.add(cb.equal(certRoot.get("user").get("id"), root.get("id")));

                if (StringUtils.hasText(criteria.universityMajor())) {
                    certPredicates.add(cb.equal(certRoot.get("certificateType"), CertificateTypeEnum.BACHELORS));
                    certPredicates.add(cb.like(cb.lower(certRoot.get("major")), "%" + criteria.universityMajor().toLowerCase() + "%"));
                }
                if (StringUtils.hasText(criteria.certificateMajor())) {
                    certPredicates.add(cb.like(cb.lower(certRoot.get("major")), "%" + criteria.certificateMajor().toLowerCase() + "%"));
                }
                if (StringUtils.hasText(criteria.certificateRank())) {
                    certPredicates.add(cb.equal(certRoot.get("rank"), criteria.certificateRank()));
                }
                if (criteria.certificateIsActive() != null) {
                    if (criteria.certificateIsActive()) {
                        certPredicates.add(cb.or(cb.isNull(certRoot.get("expiryDate")), cb.greaterThanOrEqualTo(certRoot.get("expiryDate"), LocalDate.now())));
                    } else {
                        certPredicates.add(cb.isNotNull(certRoot.get("expiryDate")));
                        certPredicates.add(cb.lessThan(certRoot.get("expiryDate"), LocalDate.now()));
                    }
                }
                if (criteria.tagIds() != null && !criteria.tagIds().isEmpty()) {
                    Join<CertificateEntity, CertificateTagEntity> tagJoin = certRoot.join("tags");
                    certPredicates.add(tagJoin.get("id").in(criteria.tagIds()));
                }

                certSubquery.select(certRoot.get("user").get("id")).where(cb.and(certPredicates.toArray(new Predicate[0])));
                predicates.add(cb.exists(certSubquery));
            }


            if (criteria.minYearsOfExperience() != null || criteria.maxYearsOfExperience() != null) {
                Subquery<Integer> expSubquery = query.subquery(Integer.class);
                Root<CertificateEntity> expRoot = expSubquery.from(CertificateEntity.class);

                List<Predicate> expPredicates = new ArrayList<>();
                expPredicates.add(cb.equal(expRoot.get("user").get("id"), root.get("id")));
                expPredicates.add(cb.equal(expRoot.get("certificateType"), CertificateTypeEnum.BACHELORS));

                // Nếu có kinh nghiệm tối thiểu
                if (criteria.minYearsOfExperience() != null) {
                    LocalDate minIssueDate = LocalDate.now().minusYears(criteria.minYearsOfExperience());
                    expPredicates.add(cb.lessThanOrEqualTo(expRoot.get("issueDate"), minIssueDate));
                }

                // Nếu có kinh nghiệm tối đa
                if (criteria.maxYearsOfExperience() != null) {
                    LocalDate maxIssueDate = LocalDate.now().minusYears(criteria.maxYearsOfExperience());
                    expPredicates.add(cb.greaterThanOrEqualTo(expRoot.get("issueDate"), maxIssueDate));
                }

                expSubquery.select(expRoot.get("user").get("id")).where(cb.and(expPredicates.toArray(new Predicate[0])));
                predicates.add(cb.exists(expSubquery));
            }

            if (StringUtils.hasText(criteria.projectRole()) || StringUtils.hasText(criteria.projectType()) || criteria.constructionLevel() != null) {
                Subquery<Integer> projectSubquery = query.subquery(Integer.class);
                Root<ProjectParticipationEntity> projectRoot = projectSubquery.from(ProjectParticipationEntity.class);
                Join<ProjectParticipationEntity, ProjectCategoryEntity> categoryJoin = projectRoot.join("projectCategory");
                List<Predicate> projectPredicates = new ArrayList<>();
                projectPredicates.add(cb.equal(projectRoot.get("user").get("id"), root.get("id")));

                if (StringUtils.hasText(criteria.projectRole())) {
                    projectPredicates.add(cb.like(cb.lower(projectRoot.get("projectRole")), "%" + criteria.projectRole().toLowerCase() + "%"));
                }
                if (StringUtils.hasText(criteria.projectType())) {
                    projectPredicates.add(cb.equal(categoryJoin.get("projectType"), criteria.projectType()));
                }
                if (criteria.constructionLevel() != null) {
                    projectPredicates.add(cb.equal(categoryJoin.get("constructionLevel"), criteria.constructionLevel()));
                }
                projectSubquery.select(projectRoot.get("user").get("id")).where(cb.and(projectPredicates.toArray(new Predicate[0])));
                predicates.add(cb.exists(projectSubquery));
            }
            if (criteria.companyIds() != null && !criteria.companyIds().isEmpty()) {
                // Subquery to find users via EmployeeContract
                Subquery<Integer> contractSubquery = query.subquery(Integer.class);
                Root<EmployeeContractEntity> contractRoot = contractSubquery.from(EmployeeContractEntity.class);
                contractSubquery.select(contractRoot.get("user").get("id"))
                        .where(
                                cb.equal(contractRoot.get("user").get("id"), root.get("id")),
                                contractRoot.get("company").get("id").in(criteria.companyIds()),
                                cb.isFalse(contractRoot.get("isDeleted")),
                                cb.lessThanOrEqualTo(contractRoot.get("effectiveDate"), LocalDate.now()),
                                cb.or(
                                        cb.isNull(contractRoot.get("expiryDate")),
                                        cb.greaterThanOrEqualTo(contractRoot.get("expiryDate"), LocalDate.now())
                                )
                        );

                // Subquery to find users via WorkExperience
                Subquery<Integer> workExpSubquery = query.subquery(Integer.class);
                Root<WorkExperienceEntity> workExpRoot = workExpSubquery.from(WorkExperienceEntity.class);
                workExpSubquery.select(workExpRoot.get("user").get("id"))
                        .where(
                                cb.equal(workExpRoot.get("user").get("id"), root.get("id")),
                                workExpRoot.get("companyCategory").get("id").in(criteria.companyIds())
                        );

                // Add a predicate that checks if the user exists in EITHER subquery
                predicates.add(cb.or(
                        cb.exists(contractSubquery),
                        cb.exists(workExpSubquery)
                ));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };

        Page<UserEntity> userPage = userRepository.findAll(spec, pageable);

        List<UsersDTO.UserListDTO> userListDTOs = userPage.getContent().stream()
                .map(user -> {
                    String deptName = (user.getDepartment() != null) ? user.getDepartment().getName() : "";
                    String companies = (user.getEmployeeContracts() != null && !user.getEmployeeContracts().isEmpty())
                            ? user.getEmployeeContracts().stream()
                            .filter(c -> c != null && Boolean.FALSE.equals(c.getIsDeleted()))
                            .filter(c -> c.getEffectiveDate() != null && !c.getEffectiveDate().isAfter(LocalDate.now()))
                            .filter(c -> c.getExpiryDate() == null || !c.getExpiryDate().isBefore(LocalDate.now()))
                            .map(c -> c.getCompany().getName())
                            .filter(Objects::nonNull)
                            .distinct()
                            .collect(Collectors.joining(", "))
                            : "";
                    String roleNames = user.getRoles().stream()
                            .filter(Objects::nonNull)
                            .map(RoleEntity::getName)
                            .filter(Objects::nonNull)
                            .collect(Collectors.joining(", "));
                    boolean isJoined = !memberIdsInProject.isEmpty() && memberIdsInProject.contains(user.getId());


                    return new UsersDTO.UserListDTO(
                            user.getId(),
                            user.getUsername(),
                            CommonUtil.generateFullName(user.getUserInfo()),
                            user.getEmail(),
                            deptName,
                            companies,
                            roleNames,
                            user.getAvatarUrl(),
                            isJoined
                    );
                })
                .collect(Collectors.toList());

        return new PaginatedResponse<>(
                userListDTOs,
                userPage.getNumber(),
                userPage.getSize(),
                userPage.getTotalElements(),
                userPage.getTotalPages()
        );
    }
}