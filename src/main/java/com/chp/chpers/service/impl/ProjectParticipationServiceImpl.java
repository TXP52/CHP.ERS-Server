// chp-cdc/chp-ers.server/CHP-CDC-CHP-ERS.Server-2d0c918971854b68040a8b3c006c6ac5787a7dc5/src/main/java/com/chp/chpers/service/impl/ProjectParticipationServiceImpl.java
package com.chp.chpers.service.impl;

import com.chp.chpers.common.constant.ErrorEnum;
import com.chp.chpers.common.constant.VerificationStatusEnum;
import com.chp.chpers.common.event.notification.ApprovalRequestCreatedEvent;
import com.chp.chpers.common.exception.APIException;
import com.chp.chpers.common.util.CommonUtil;
import com.chp.chpers.config.security.authz.OwnerPermissionChecker;
import com.chp.chpers.dto.ProjectParticipationDTO;
import com.chp.chpers.entity.*;
import com.chp.chpers.model.PaginatedResponse;
import com.chp.chpers.repository.*;
import com.chp.chpers.service.ProjectParticipationService;
import com.chp.chpers.util.CommonUtils;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class ProjectParticipationServiceImpl implements ProjectParticipationService {

    private final ProjectParticipationRepository projectParticipationRepo;
    private final UserRepository userRepo;
    private final ProjectCategoryRepository projectCategoryRepo;
    private final CompanyCategoryRepository companyCategoryRepo;
    private final ApprovalRequestRepository approvalRepo;
    private final ApplicationEventPublisher eventPublisher;
    private final OwnerPermissionChecker ownerPerm;

    private ObjectNode toProjectParticipationSnapshot(ProjectParticipationEntity pp) {
        ObjectNode node = CommonUtils.MAPPER.createObjectNode();
        if (pp == null) return node;

        node.put("userId", pp.getUser() != null ? pp.getUser().getId() : null);
        node.put("projectCategoryId", pp.getProjectCategory() != null ? pp.getProjectCategory().getId() : null);
        if (pp.getWorkedForCompanyCategory() != null) {
            node.put("workedForCompanyCategoryId", pp.getWorkedForCompanyCategory().getId());
        }
        node.put("projectNameSnapshot", pp.getProjectNameSnapshot());
        node.put("projectRole", pp.getProjectRole());
        node.put("responsibilities", pp.getResponsibilities());
        if (pp.getStartDate() != null) {
            node.put("startDate", pp.getStartDate().toString());
        }
        if (pp.getEndDate() != null) {
            node.put("endDate", pp.getEndDate().toString());
        }
        node.put("teamSize", pp.getTeamSize());
        node.put("technologiesUsed", pp.getTechnologiesUsed());
        node.put("achievements", pp.getAchievements());
        node.put("version", pp.getVersion());

        // --- BỔ SUNG TRƯỜNG XÁC MINH VÀO SNAPSHOT ---
        if (pp.getVerificationStatus() != null) {
            node.put("verificationStatus", pp.getVerificationStatus().name());
        }
        // ---------------------------------------------

        node.put("updatedAt", LocalDateTime.now().toString());
        node.put("updatedBy", CommonUtils.getCurrentUserName());
        return node;
    }

    @Override
    @Transactional
    public Integer addProjectParticipation(ProjectParticipationDTO.CreateProjectParticipationRequest request) {
        UserEntity user = userRepo.findById(request.userId())
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "User ID không tìm thấy: " + request.userId()));

        ProjectCategoryEntity projectCategory = projectCategoryRepo.findById(request.projectCategoryId())
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "ProjectCategory ID không tìm thấy: " + request.projectCategoryId()));

        CompanyCategoryEntity workedForCompany = null;
        if (request.workedForCompanyCategoryId() != null) {
            workedForCompany = companyCategoryRepo.findById(request.workedForCompanyCategoryId())
                    .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "WorkedForCompanyCategory ID không tìm thấy: " + request.workedForCompanyCategoryId()));
        }

        ProjectParticipationEntity participation = ProjectParticipationEntity.builder()
                .user(user)
                .projectCategory(projectCategory)
                .workedForCompanyCategory(workedForCompany)
                .projectNameSnapshot(request.projectNameSnapshot() != null ? request.projectNameSnapshot() : projectCategory.getProjectName())
                .projectRole(request.projectRole())
                .responsibilities(request.responsibilities())
                .startDate(request.startDate())
                .endDate(request.endDate())
                .teamSize(request.teamSize())
                .technologiesUsed(request.technologiesUsed())
                .achievements(request.achievements())
                .createdAt(LocalDateTime.now())
                .createdBy(CommonUtils.getCurrentUserName())
                .updatedAt(LocalDateTime.now())
                .updatedBy(CommonUtils.getCurrentUserName())
                .isDeleted(false)
                .version(1)
                .history(CommonUtils.MAPPER.createArrayNode())
                .verificationStatus(VerificationStatusEnum.PENDING)
                .build();

        if (ownerPerm.canAutoVerify(participation.getUser(), "PROJECT_PARTICIPATION")) {
            participation.setVerificationStatus(VerificationStatusEnum.VERIFIED);
            participation.setVerifiedAt(LocalDateTime.now());
            participation.setVerifiedBy(CommonUtils.getCurrentUserName());
        } else {
            participation.setVerificationStatus(VerificationStatusEnum.PENDING);
        }

        ProjectParticipationEntity savedEntity = projectParticipationRepo.save(participation);

        if (savedEntity.getVerificationStatus() == VerificationStatusEnum.PENDING) {
            createVerificationRequest(savedEntity.getUser(), savedEntity);
        }

        return savedEntity.getId();
    }

    @Override
    @Transactional
    public void updateProjectParticipation(Integer ppId, ProjectParticipationDTO.UpdateProjectParticipationRequest request) {
        ProjectParticipationEntity participation = projectParticipationRepo.findById(ppId)
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "ProjectParticipation ID không tìm thấy: " + ppId));

        ProjectCategoryEntity projectCategory = projectCategoryRepo.findById(request.projectCategoryId())
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "ProjectCategory ID không tìm thấy: " + request.projectCategoryId()));

        CompanyCategoryEntity workedForCompany = null;
        if (request.workedForCompanyCategoryId() != null) {
            workedForCompany = companyCategoryRepo.findById(request.workedForCompanyCategoryId())
                    .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "WorkedForCompanyCategory ID không tìm thấy: " + request.workedForCompanyCategoryId()));
        }

        ObjectNode snapshot = toProjectParticipationSnapshot(participation);
        ArrayNode newHistory = CommonUtils.appendHistory(participation.getHistory(), snapshot);
        participation.setHistory(newHistory);

        participation.setProjectCategory(projectCategory);
        participation.setWorkedForCompanyCategory(workedForCompany);
        participation.setProjectNameSnapshot(request.projectNameSnapshot() != null ? request.projectNameSnapshot() : projectCategory.getProjectName());
        participation.setProjectRole(request.projectRole());
        participation.setResponsibilities(request.responsibilities());
        participation.setStartDate(request.startDate());
        participation.setEndDate(request.endDate());
        participation.setTeamSize(request.teamSize());
        participation.setTechnologiesUsed(request.technologiesUsed());
        participation.setAchievements(request.achievements());
        participation.setUpdatedAt(LocalDateTime.now());
        participation.setUpdatedBy(CommonUtils.getCurrentUserName());

        if (ownerPerm.canAutoVerify(participation.getUser(), "PROJECT_PARTICIPATION")) {
            participation.setVerificationStatus(VerificationStatusEnum.VERIFIED);
            participation.setVerifiedAt(LocalDateTime.now());
            participation.setVerifiedBy(CommonUtils.getCurrentUserName());
        } else {
            participation.setVerificationStatus(VerificationStatusEnum.PENDING);
            participation.setVerifiedAt(null);
            participation.setVerifiedBy(null);
            participation.setVerificationNotes(null);
        }

        projectParticipationRepo.save(participation);

        if (participation.getVerificationStatus() == VerificationStatusEnum.PENDING) {
            createVerificationRequest(participation.getUser(), participation);
        }
    }

    private void createVerificationRequest(UserEntity user, ProjectParticipationEntity participation) {
        if (user.getDepartment() == null || user.getDepartment().getDepartmentHead() == null) {
            log.warn("Không thể tạo yêu cầu xác minh cho ProjectParticipation ID {} vì user {} chưa có Trưởng phòng.", participation.getId(), user.getUsername());
            return;
        }
        UserEntity approver = user.getDepartment().getDepartmentHead();

        ObjectNode payload = CommonUtils.MAPPER.createObjectNode();
        payload.put("entityType", "ProjectParticipation");
        payload.put("entityId", participation.getId());

        String description = String.format("Xác minh kinh nghiệm dự án '%s' cho %s",
                participation.getProjectNameSnapshot(),
                CommonUtil.generateFullName(user.getUserInfo()));

        ApprovalRequestEntity request = ApprovalRequestEntity.builder()
                .requestType("VERIFY_PROJECT_PARTICIPATION")
                .description(description)
                .status(0)
                .payload(payload)
                .payloadClassName(ProjectParticipationEntity.class.getName())
                .targetMethodName("verify")
                .requesterId(CommonUtils.getCurrentUserId())
                .requesterUsername(CommonUtils.getCurrentUserName())
                .assigneeId(approver.getId())
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .history(CommonUtils.MAPPER.createArrayNode())
                .build();

        ApprovalRequestEntity savedRequest = approvalRepo.save(request);
        eventPublisher.publishEvent(new ApprovalRequestCreatedEvent(this, savedRequest.getId()));
    }

    @Override
    @Transactional
    public void deleteProjectParticipation(Integer projectParticipationId) {
        ProjectParticipationEntity participation = projectParticipationRepo.findById(projectParticipationId)
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "ProjectParticipation ID không tìm thấy: " + projectParticipationId));

        ObjectNode snapshot = toProjectParticipationSnapshot(participation);
        ArrayNode newHistory = CommonUtils.appendHistory(participation.getHistory(), snapshot);
        participation.setHistory(newHistory);

        participation.setIsDeleted(true);
        participation.setUpdatedAt(LocalDateTime.now());
        participation.setUpdatedBy(CommonUtils.getCurrentUserName());

        projectParticipationRepo.save(participation);
    }

    @Override
    public ProjectParticipationDTO.ProjectParticipationDetail getProjectParticipationDetail(Integer ppId) {
        ProjectParticipationEntity pp = projectParticipationRepo.findById(ppId)
                .filter(entity -> !Boolean.TRUE.equals(entity.getIsDeleted()))
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "ProjectParticipation ID không tìm thấy: " + ppId));

        UserEntity user = pp.getUser();
        ProjectCategoryEntity pc = pp.getProjectCategory();
        CompanyCategoryEntity wfc = pp.getWorkedForCompanyCategory();

        return ProjectParticipationDTO.ProjectParticipationDetail.builder()
                .id(pp.getId())
                .userId(user != null ? user.getId() : null)
                .userName(user != null ? user.getUsername() : null)
                .projectCategoryId(pc != null ? pc.getId() : null)
                .projectCategoryName(pc != null ? pc.getProjectName() : null)
                .workedForCompanyCategoryId(wfc != null ? wfc.getId() : null)
                .workedForCompanyCategoryName(wfc != null ? wfc.getCompanyName() : null)
                .projectNameSnapshot(pp.getProjectNameSnapshot())
                .projectRole(pp.getProjectRole())
                .responsibilities(pp.getResponsibilities())
                .startDate(pp.getStartDate())
                .endDate(pp.getEndDate())
                .teamSize(pp.getTeamSize())
                .technologiesUsed(pp.getTechnologiesUsed())
                .achievements(pp.getAchievements())
                .createdAt(pp.getCreatedAt())
                .createdBy(pp.getCreatedBy())
                .updatedAt(pp.getUpdatedAt())
                .updatedBy(pp.getUpdatedBy())
                .version(pp.getVersion())
                // --- TRẢ VỀ CÁC TRƯỜNG XÁC MINH ---
                .verificationStatus(pp.getVerificationStatus())
                .verifiedBy(pp.getVerifiedBy())
                .verifiedAt(pp.getVerifiedAt())
                .verificationNotes(pp.getVerificationNotes())
                // ------------------------------------
                .build();
    }

    @Override
    public PaginatedResponse<ProjectParticipationDTO.ProjectParticipationListItem> listProjectParticipationsByUser(
            Integer userId, int page, int size, String sortBy, String sortDir) {

        userRepo.findById(userId)
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "User ID không tìm thấy: " + userId));

        Sort sort = Sort.by(sortBy == null || sortBy.isBlank() ? "startDate" : sortBy);
        sort = "desc".equalsIgnoreCase(sortDir) ? sort.descending() : sort.ascending();

        Pageable pageable = PageRequest.of(page, size, sort);
        Page<ProjectParticipationEntity> pageData = projectParticipationRepo.findByUser_IdAndIsDeletedFalse(userId, pageable);

        var items = pageData.getContent().stream()
                .map(pp -> ProjectParticipationDTO.ProjectParticipationListItem.builder()
                        .id(pp.getId())
                        .projectNameSnapshot(pp.getProjectNameSnapshot())
                        .projectRole(pp.getProjectRole())
                        .startDate(pp.getStartDate())
                        .endDate(pp.getEndDate())
                        .technologiesUsed(pp.getTechnologiesUsed())
                        .verificationStatus(pp.getVerificationStatus())
                        // ------------------------------------
                        .build())
                .collect(Collectors.toList());

        return PaginatedResponse.<ProjectParticipationDTO.ProjectParticipationListItem>builder()
                .data(items)
                .currentPage(pageData.getNumber())
                .pageSize(pageData.getSize())
                .totalItems(pageData.getTotalElements())
                .totalPages(pageData.getTotalPages())
                .build();
    }
}