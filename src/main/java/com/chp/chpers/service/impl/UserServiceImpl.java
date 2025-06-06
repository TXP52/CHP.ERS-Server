package com.chp.chpers.service.impl;

import com.chp.chpers.common.constant.CertificateTypeEnum;
import com.chp.chpers.common.constant.ErrorEnum;
import com.chp.chpers.common.exception.APIException;
import com.chp.chpers.common.util.CommonUtil;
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
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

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

    @Override
    public PaginatedResponse<UsersDTO.UserSearchItemDTO> searchUsers(
            String searchTerm, int page, int size, String sortBy, String sortDir) {

        Sort sort = Sort.by(StringUtils.hasText(sortBy) ? sortBy : "username"); // Default to username if sortBy is blank
        sort = "asc".equalsIgnoreCase(sortDir) ? sort.ascending() : sort.descending();
        Pageable pageable = PageRequest.of(page, size, sort);

        Specification<UserEntity> spec = (root, query, cb) -> {
            if (!StringUtils.hasText(searchTerm)) {
                // If no search term, return all non-deleted users.
                // You might want to return an empty list or throw an error if searchTerm is mandatory.
                return cb.equal(root.get("isDeleted"), false);
            }
            String likePattern = "%" + searchTerm.toLowerCase() + "%";

            // Join UserInfoEntity for fullName search. Use LEFT join to include users without userInfo.
            Join<UserEntity, UserInfoEntity> userInfoJoin = root.join("userInfo", JoinType.LEFT);

            Predicate usernamePredicate = cb.like(cb.lower(root.get("username")), likePattern);
            Predicate firstNamePredicate = cb.like(cb.lower(userInfoJoin.get("firstName")), likePattern);
            Predicate lastNamePredicate = cb.like(cb.lower(userInfoJoin.get("lastName")), likePattern);

            // Combine predicates: username OR firstName OR lastName, and user is not deleted
            Predicate searchPredicate = cb.or(usernamePredicate, firstNamePredicate, lastNamePredicate);
            Predicate notDeletedPredicate = cb.equal(root.get("isDeleted"), false);

            return cb.and(searchPredicate, notDeletedPredicate);
        };

        Page<UserEntity> userPage = userRepository.findAll(spec, pageable);

        List<UsersDTO.UserSearchItemDTO> dtoList = userPage.getContent().stream()
                .map(user -> new UsersDTO.UserSearchItemDTO(
                                user.getId(),
                                user.getUsername(),
                        CommonUtil.generateFullName(user.getUserInfo()),
                        user.getAvatarUrl()
                        )
                )
                .collect(Collectors.toList());

        return new PaginatedResponse<>(
                dtoList,
                userPage.getNumber(),
                userPage.getSize(),
                userPage.getTotalElements(),
                userPage.getTotalPages()
        );
    }

    // Lấy chi tiết thông tin người dùng
    @Override
    public UsersDTO.UserDTO getUserDetail(Integer userId) {
        UserEntity user = userRepository.findById(userId)
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Không tìm thấy người dùng với ID " + userId));

        UserInfoEntity info = user.getUserInfo();
        UsersDTO.UserInfoDTO infoDto = new UsersDTO.UserInfoDTO(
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
                info != null ? info.getUpdatedBy() : null
        );

        return new UsersDTO.UserDTO(
                user.getId(),
                user.getUsername(),
                user.getEmail(),
                user.getAvatarUrl(),
                user.getRoles().stream().map(role -> new UsersDTO.RoleDTO(role.getName())).collect(Collectors.toSet()),
                infoDto
        );
    }



    @Override
    public PaginatedResponse<UsersDTO.UserListDTO> getUserList(
            String role,
            String department,
            String company,
            String sortBy,
            String sortDir,
            int page,
            int size
    ) {
        // 1. Xây dựng Sort/Pageable
        Sort sort = Sort.by(sortBy);
        sort = "asc".equalsIgnoreCase(sortDir) ? sort.ascending() : sort.descending();
        Pageable pageable = PageRequest.of(page, size, sort);

        // 2. Lấy page từ repository (chưa filter) - lưu ý: pagination vẫn theo tổng số bản ghi
        Page<UserEntity> pageUsers = userRepository.findAll(pageable);
        List<UserEntity> users = pageUsers.getContent();

        // 3. Lọc và chuyển sang DTO (sử dụng null-safe checks)
        List<UsersDTO.UserListDTO> userList = users.stream()
                .filter(user -> {
                    // (A) Lọc theo role nếu parameter role != null
                    boolean matchesRole = true;
                    if (role != null) {
                        // Nếu user.getRoles() là null hoặc r.getName() không khớp, matchesRole = false
                        if (user.getRoles() == null || user.getRoles().isEmpty()) {
                            matchesRole = false;
                        } else {
                            matchesRole = user.getRoles().stream()
                                    .anyMatch(r -> r != null && role.equals(r.getName()));
                        }
                    }

                    // (B) Lọc theo department nếu parameter department != null
                    boolean matchesDept = true;
                    if (department != null) {
                        matchesDept = user.getDepartment() != null
                                && department.equals(user.getDepartment().getName());
                    }

                    // (C) Lọc theo company nếu parameter company != null
                    boolean matchesCompany = true;
                    if (company != null) {
                        if (user.getDirectedCompanies() == null || user.getDirectedCompanies().isEmpty()) {
                            matchesCompany = false;
                        } else {
                            matchesCompany = user.getDirectedCompanies().stream()
                                    .anyMatch(c -> c != null && company.equals(c.getName()));
                        }
                    }

                    return matchesRole && matchesDept && matchesCompany;
                })
                .map(user -> {
                    // Xây dựng fullName một cách an toàn (nếu userInfo null, trả chuỗi rỗng hoặc username)
                    String fullName;
                    if (user.getUserInfo() != null) {
                        String fn = user.getUserInfo().getFirstName();
                        String ln = user.getUserInfo().getLastName();
                        // nếu cả firstName và lastName đều null thì fullName = ""
                        if (fn == null && ln == null) {
                            fullName = "";
                        } else if (fn == null) {
                            fullName = ln;
                        } else if (ln == null) {
                            fullName = fn;
                        } else {
                            fullName = fn + " " + ln;
                        }
                    } else {
                        fullName = "";
                    }

                    // Lấy tên department an toàn
                    String deptName = (user.getDepartment() != null)
                            ? user.getDepartment().getName()
                            : "";

                    // Lấy danh sách company (directedCompanies) an toàn
                    String companies = "";
                    if (user.getDirectedCompanies() != null && !user.getDirectedCompanies().isEmpty()) {
                        companies = user.getDirectedCompanies().stream()
                                .filter(Objects::nonNull)
                                .map(CompanyEntity::getName)
                                .filter(Objects::nonNull)
                                .collect(Collectors.joining(","));
                    }

                    // Lấy danh sách role names an toàn
                    String roleNames = "";
                    if (user.getRoles() != null && !user.getRoles().isEmpty()) {
                        roleNames = user.getRoles().stream()
                                .filter(Objects::nonNull)
                                .map(RoleEntity::getName)
                                .filter(Objects::nonNull)
                                .collect(Collectors.joining(","));
                    }

                    return new UsersDTO.UserListDTO(
                            user.getId(),
                            user.getUsername(),
                            fullName,
                            user.getEmail(),
                            deptName,
                            companies,
                            roleNames,
                            user.getAvatarUrl()
                    );
                })
                .collect(Collectors.toList());

        // 4. Tính toán tổng số bản ghi (totalItems) và số trang (totalPages)
        long totalItems = userRepository.count();
        int totalPages = (int) Math.ceil((double) totalItems / size);

        // 5. Trả về kết quả
        return new PaginatedResponse<>(
                userList,
                page,
                size,
                totalItems,
                totalPages
        );
    }

    @Transactional
    @Override
    public void updateUser(Integer userId, UsersDTO.UserInfoDTO dto) {

        UserEntity user = userRepository.findById(userId)
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND,
                        "Không tìm thấy user ID " + userId));

        UserInfoEntity ui = user.getUserInfo();
        if (ui == null) throw new APIException(ErrorEnum.INVALID_REQUEST,"User chưa có UserInfo");

        /*---- 1. Lưu snapshot vào history (JsonNode) ----*/
        ObjectNode snap = CommonUtils.toUserInfoSnapshot(ui);
        ArrayNode newHistory = CommonUtils.appendHistory(ui.getHistory(), snap);
        ui.setHistory(newHistory);          // set trực tiếp JsonNode

        /*---- 2. Cập nhật field ----*/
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

        userRepository.save(user);          // Hibernate sẽ flush JsonNode → jsonb
    }


    // Cập nhật thông tin hợp đồng của người dùng
    @Override
    public void updateUserContract(Integer userId, UsersDTO.EmployeeContractDTO employeeContractDTO) {
        UserEntity user = userRepository.findById(userId)
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Không tìm thấy người dùng với ID " + userId));

        EmployeeContractEntity contract = new EmployeeContractEntity();
        contract.setUser(user);
        contract.setContractNo(employeeContractDTO.contractNo());
        contract.setEffectiveDate(employeeContractDTO.effectiveDate());
        contract.setExpiryDate(employeeContractDTO.expiryDate());
        contract.setFileUrl(employeeContractDTO.fileUrl());

        employeeContractRepository.save(contract);
    }

    @Override
    public FilterOptionsDTO.FilterOptionsResponse getFilterOptions() {
        // <<< BỔ SUNG: Logic thật, không giả sử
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
                // Nếu muốn tìm người có TẤT CẢ các skill, thêm vào cuối: .groupBy(skillRoot.get("user").get("id")).having(cb.count(skillRoot.get("skill")) .equal(criteria.skillIds().size()))
                predicates.add(cb.exists(skillSubquery));
            }

            // --- Lọc theo Bằng cấp & Chứng chỉ ---
            // (Code này đã được gộp và tối ưu hơn)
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

            // --- Lọc theo Kinh nghiệm làm việc ---

            // <<< THAY ĐỔI: Sửa lỗi logic tính số năm kinh nghiệm
            if (criteria.minYearsOfExperience() != null && criteria.minYearsOfExperience() > 0) {
                Subquery<Integer> expSubquery = query.subquery(Integer.class);
                Root<CertificateEntity> expRoot = expSubquery.from(CertificateEntity.class);
                LocalDate pastDate = LocalDate.now().minusYears(criteria.minYearsOfExperience());

                expSubquery.select(expRoot.get("user").get("id"))
                        .where(
                                cb.equal(expRoot.get("user").get("id"), root.get("id")),
                                cb.equal(expRoot.get("certificateType"), CertificateTypeEnum.BACHELORS),
                                cb.lessThanOrEqualTo(expRoot.get("issueDate"), pastDate) // Kiểm tra trực tiếp tại đây
                        );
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
                Subquery<Integer> companySubquery = query.subquery(Integer.class);
                Root<WorkExperienceEntity> companyRoot = companySubquery.from(WorkExperienceEntity.class);
                companySubquery.select(companyRoot.get("user").get("id"))
                        .where(cb.equal(companyRoot.get("user").get("id"), root.get("id")),
                                companyRoot.get("companyCategory").get("id").in(criteria.companyIds()));
                predicates.add(cb.exists(companySubquery));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };

        Page<UserEntity> userPage = userRepository.findAll(spec, pageable);

        List<UsersDTO.UserListDTO> userListDTOs = userPage.getContent().stream()
                .map(user -> {
                    String deptName = (user.getDepartment() != null) ? user.getDepartment().getName() : "";
                    String companies = user.getDirectedCompanies().stream()
                            .filter(Objects::nonNull)
                            .map(CompanyEntity::getName)
                            .filter(Objects::nonNull)
                            .collect(Collectors.joining(", "));
                    String roleNames = user.getRoles().stream()
                            .filter(Objects::nonNull)
                            .map(RoleEntity::getName)
                            .filter(Objects::nonNull)
                            .collect(Collectors.joining(", "));

                    return new UsersDTO.UserListDTO(
                            user.getId(),
                            user.getUsername(),
                            CommonUtil.generateFullName(user.getUserInfo()),
                            user.getEmail(),
                            deptName,
                            companies,
                            roleNames,
                            user.getAvatarUrl()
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
