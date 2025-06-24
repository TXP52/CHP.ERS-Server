package com.chp.chpers.service.impl;

import com.chp.chpers.common.constant.ErrorEnum;
import com.chp.chpers.common.exception.APIException;
import com.chp.chpers.common.util.CommonUtil;
import com.chp.chpers.dto.AuditDTO.*;
import com.chp.chpers.dto.AuthzDTO;
import com.chp.chpers.entity.*;
import com.chp.chpers.entity.log.RolePermissionLogEntity;
import com.chp.chpers.entity.log.UserRoleLogEntity;
import com.chp.chpers.repository.*;
import com.chp.chpers.service.AuditService;
import com.chp.chpers.util.CommonUtils;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AuditServiceImpl implements AuditService {

    private final UserRoleLogRepository        userRoleLogRepo;
    private final RolePermissionLogRepository  rolePermLogRepo;
    private final UserRepository userRepo;
    private final RoleRepository roleRepo;
    private final PermissionRepository permRepo;
    private final EmployeeContractRepository contractRepo;
    private final DepartmentRepository deptRepo;
    private final CompanyRepository companyRepo;
    private final SkillRepository              skillRepo;
    private final UserSkillRepository          userSkillRepo;
    private final CertificateRepository        certificateRepo;
    private final WorkExperienceRepository workExperienceRepo;
    private final ProjectParticipationRepository projectParticipationRepo;
    private final TaskRepository taskRepo;
    private final ProjectRepository projectRepo;


    @Override
    public List<UserRoleLogDto> getUserRoleLogs(Integer userId) {
        List<UserRoleLogEntity> entities = (userId == null)
                ? userRoleLogRepo.findAllByOrderByChangedAtDesc()
                : userRoleLogRepo.findByUserIdOrderByChangedAtDesc(userId);

        return entities.stream()
                .map(this::toDtoUserRole)
                .collect(Collectors.toList());
    }

    @Override
    public List<UserRoleLogDto> getAllUserRoleLogs() {
        return getUserRoleLogs(null);
    }

    @Override
    public List<RolePermissionLogDto> getRolePermissionLogs(Integer roleId) {
        List<RolePermissionLogEntity> entities = (roleId == null)
                ? rolePermLogRepo.findAllByOrderByChangedAtDesc()
                : rolePermLogRepo.findByRoleIdOrderByChangedAtDesc(roleId);

        return entities.stream()
                .map(this::toDtoRolePerm)
                .collect(Collectors.toList());
    }

    @Override
    public List<RolePermissionLogDto> getAllRolePermissionLogs() {
        return getRolePermissionLogs(null);
    }

    /**
     * Chuyển từ entity UserRoleLogEntity → DTO, kèm thêm userName + roleName
     */
    private UserRoleLogDto toDtoUserRole(UserRoleLogEntity e) {
        // Lookup userName
        String userName = userRepo.findById(e.getUserId())
                .map(UserEntity::getUsername)
                .orElse("<Unknown User>");

        // Lookup roleName
        String roleName = roleRepo.findById(e.getRoleId())
                .map(RoleEntity::getName)
                .orElse("<Unknown Role>");

        return new UserRoleLogDto(
                e.getId(),
                e.getUserId(),
                userName,
                e.getRoleId(),
                roleName,
                e.getAction(),
                e.getChangedAt(),
                e.getChangedBy()
        );
    }

    /**
     * Chuyển từ entity RolePermissionLogEntity → DTO, kèm thêm roleName + permissionResource/operation
     */
    private RolePermissionLogDto toDtoRolePerm(RolePermissionLogEntity e) {
        // 1. Tìm roleName
        String roleName = roleRepo.findById(e.getRoleId())
                .map(RoleEntity::getName)
                .orElse("<Unknown Role>");

        // 2. Tìm toàn bộ PermissionEntity (hãy chắc chắn nó có resource non-null)
        PermissionEntity perm = permRepo.findById(e.getPermissionId())
                .orElse(null);

        String permissionResource = (perm != null && perm.getResource() != null)
                ? perm.getResource().getCode()
                : "<Unknown Resource>";

        String permissionOperation = (perm != null && perm.getOperation() != null)
                ? perm.getOperation().name()
                : "<Unknown Operation>";

        // *** 3. Lấy đúng “resource description” (từ ResourceEntity) ***
        String resourceDescription = (perm != null
                && perm.getResource() != null
                && perm.getResource().getDescription() != null)
                ? perm.getResource().getDescription()
                : "<No Resource Description>";

        // 4. Build DTO (theo thứ tự record định nghĩa)
        return new RolePermissionLogDto(
                e.getId(),
                e.getRoleId(),
                roleName,
                e.getPermissionId(),
                permissionResource,
                permissionOperation,
                resourceDescription,
                e.getAction(),
                e.getChangedAt(),
                e.getChangedBy()
        );
    }




    @Override
    public List<AuthzDTO.PermissionForUserDto> getResourcesByUser(Integer userId) {
        // 1. Lấy UserEntity; nếu không tìm thấy, ném exception
        UserEntity user = userRepo.findById(userId)
                .orElseThrow(() -> new APIException(
                        ErrorEnum.RESOURCE_NOT_FOUND,
                        "Không tìm thấy user ID " + userId
                ));

        // 2. Lấy tập UserPermissionEntity (direct permissions) – nếu null, trả list rỗng
        Set<UserPermissionEntity> userPerms = user.getUserPermissions();
        if (userPerms == null || userPerms.isEmpty()) {
            return Collections.emptyList();
        }

        // 3. Map từng UserPermissionEntity sang PermissionForUserDto
        return userPerms.stream()
                .map(up -> {
                    PermissionEntity p = up.getPermission();
                    // resource code
                    String resourceCode = p.getResource().getCode();

                    // resource description (có thể null nếu không có mô tả)
                    String resourceDescription = p.getResource().getDescription() != null
                            ? p.getResource().getDescription()
                            : "<No Resource Description>";
                    // operation name
                    String operationName = p.getOperation().name();
                    // mô tả quyền
                    // expiration date (epoch millis) hoặc null
                    Long expirationDate = up.getExpiresAt() == null
                            ? null
                            : CommonUtil.parseLocalDateTimeToLong(up.getExpiresAt());
                    // createdBy (có thể null nếu chưa set)
                    String createdBy = up.getCreatedBy();
                    // createdAt (epoch millis) hoặc null nếu createdAt null
                    Long createdAt = up.getCreatedAt() == null
                            ? null
                            : CommonUtil.parseLocalDateTimeToLong(up.getCreatedAt());

                    return new AuthzDTO.PermissionForUserDto(
                            resourceCode,
                            resourceDescription,
                            operationName,
                            expirationDate,
                            createdBy,
                            createdAt
                    );
                })
                .collect(Collectors.toList());
    }

    @Override
    public JsonNode getHistoryforUserInfo(Integer userId) {
        UserEntity user = userRepo.findById(userId)
                .orElseThrow(() -> new APIException(
                        ErrorEnum.RESOURCE_NOT_FOUND,
                        "Không tìm thấy user ID " + userId
                ));
        return user.getUserInfo().getHistory();
    }

    @Override
    public JsonNode getHistoryForEmployeeContract(Integer contractId) {
        EmployeeContractEntity ec = contractRepo
                .findById(contractId)
                .orElseThrow(() -> new APIException(
                        ErrorEnum.RESOURCE_NOT_FOUND,
                        "Không tìm thấy hợp đồng ID " + contractId
                ));
        return ec.getHistory();

    }

    @Override
    public JsonNode getDepartmentHistory(Integer id) {
        DepartmentEntity dept = deptRepo.findByIdAndIsDeletedFalse(id);
        if (dept == null) {
            throw new APIException(ErrorEnum.RESOURCE_NOT_FOUND,
                    "Không tìm thấy phòng ban id: " + id);
        }
        JsonNode hist = dept.getHistory();
        return hist != null ? hist : CommonUtils.MAPPER.createArrayNode();
    }

    @Override
    public JsonNode getCompanyHistory(Integer id) {
        CompanyEntity c = companyRepo.findByIdAndIsDeletedFalse(id);
        if (c == null) {
            throw new APIException(ErrorEnum.RESOURCE_NOT_FOUND,
                    "Không tìm thấy công ty với id: " + id);
        }
        JsonNode hist = c.getHistory();
        return hist != null ? hist : CommonUtils.MAPPER.createArrayNode();
    }

    @Override
    public JsonNode getSkillHistory(Integer skillId) {
        SkillEntity s = skillRepo.findById(skillId)
                .orElseThrow(() -> new APIException(
                        ErrorEnum.RESOURCE_NOT_FOUND,
                        "Không tìm thấy Skill ID " + skillId
                ));
        JsonNode hist = s.getHistory();
        return hist != null ? hist : CommonUtils.MAPPER.createArrayNode();
    }

    @Override
    public JsonNode getUserSkillHistory(Integer userSkillId) {
        UserSkillEntity us = userSkillRepo.findById(userSkillId)
                .orElseThrow(() -> new APIException(
                        ErrorEnum.RESOURCE_NOT_FOUND,
                        "Không tìm thấy UserSkill ID " + userSkillId
                ));
        JsonNode hist = us.getHistory();
        return hist != null ? hist : CommonUtils.MAPPER.createArrayNode();
    }

    @Override
    public JsonNode getCertificateHistory(Integer certificateId) {
        CertificateEntity c = certificateRepo.findById(certificateId)
                .orElseThrow(() -> new APIException(
                        ErrorEnum.RESOURCE_NOT_FOUND,
                        "Không tìm thấy Certificate ID " + certificateId
                ));
        JsonNode hist = c.getHistory();
        return hist != null ? hist : CommonUtils.MAPPER.createArrayNode();
    }


    @Override
    public JsonNode getRoleLog(Integer id) {
        RoleEntity role = roleRepo.findById(id)
                .orElseThrow(() -> new APIException(
                        ErrorEnum.RESOURCE_NOT_FOUND,
                        "Không tìm thấy Role ID " + id
                ));
        return role.getHistory() != null ? role.getHistory() : CommonUtils.MAPPER.createArrayNode();
    }


    @Override
    public JsonNode getWorkExperienceHistory(Integer workExperienceId) {
        WorkExperienceEntity we = workExperienceRepo.findById(workExperienceId)
                .orElseThrow(() -> new APIException(
                        ErrorEnum.RESOURCE_NOT_FOUND, //
                        "Không tìm thấy WorkExperience ID " + workExperienceId
                ));
        JsonNode hist = we.getHistory();
        return hist != null ? hist : CommonUtils.MAPPER.createArrayNode(); //
    }

    @Override
    public JsonNode getProjectParticipationHistory(Integer projectParticipationId) {
        ProjectParticipationEntity pp = projectParticipationRepo.findById(projectParticipationId)
                .orElseThrow(() -> new APIException(
                        ErrorEnum.RESOURCE_NOT_FOUND, //
                        "Không tìm thấy ProjectParticipation ID " + projectParticipationId
                ));
        JsonNode hist = pp.getHistory();
        return hist != null ? hist : CommonUtils.MAPPER.createArrayNode(); //
    }

    @Override
    public JsonNode getTaskHistory(Integer taskId) {
        TaskEntity task = taskRepo.findById(taskId)
                .orElseThrow(() -> new APIException(
                        ErrorEnum.RESOURCE_NOT_FOUND,
                        "Không tìm thấy Task ID " + taskId
                ));
        JsonNode hist = task.getHistory();
        // Đảm bảo luôn trả về một mảng JSON, kể cả khi history là null
        return hist != null && hist.isArray() ? hist : CommonUtils.MAPPER.createArrayNode();
    }

    @Override
    public JsonNode getProjectHistory(Integer projectId) {
        ProjectEntity projectHistory = projectRepo.findById(projectId)
                .orElseThrow(() -> new APIException(
                        ErrorEnum.RESOURCE_NOT_FOUND, //
                        "Không tìm thấy Project ID " + projectId
                ));
        JsonNode history = projectHistory.getHistory();
        return history != null ? history : CommonUtils.MAPPER.createArrayNode();
    }
}
