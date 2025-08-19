// chp-cdc/chp-ers.server/CHP-CDC-CHP-ERS.Server-2d0c918971854b68040a8b3c006c6ac5787a7dc5/src/main/java/com/chp/chpers/service/impl/WorkExperienceServiceImpl.java
package com.chp.chpers.service.impl;

import com.chp.chpers.common.constant.ErrorEnum;
import com.chp.chpers.common.constant.VerificationStatusEnum;
import com.chp.chpers.common.event.notification.ApprovalRequestCreatedEvent;
import com.chp.chpers.common.exception.APIException;
import com.chp.chpers.common.util.CommonUtil;
import com.chp.chpers.config.security.authz.OwnerPermissionChecker;
import com.chp.chpers.dto.WorkExperienceDTO;
import com.chp.chpers.entity.ApprovalRequestEntity;
import com.chp.chpers.entity.CompanyCategoryEntity;
import com.chp.chpers.entity.UserEntity;
import com.chp.chpers.entity.WorkExperienceEntity;
import com.chp.chpers.model.PaginatedResponse;
import com.chp.chpers.repository.ApprovalRequestRepository;
import com.chp.chpers.repository.CompanyCategoryRepository;
import com.chp.chpers.repository.UserRepository;
import com.chp.chpers.repository.WorkExperienceRepository;
import com.chp.chpers.service.WorkExperienceService;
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
public class WorkExperienceServiceImpl implements WorkExperienceService {

    private final WorkExperienceRepository workExperienceRepo;
    private final UserRepository userRepo;
    private final CompanyCategoryRepository companyCategoryRepo;
    private final ApprovalRequestRepository approvalRepo;
    private final ApplicationEventPublisher eventPublisher;
    private final OwnerPermissionChecker ownerPerm;

    private ObjectNode toWorkExperienceSnapshot(WorkExperienceEntity we) {
        ObjectNode node = CommonUtils.MAPPER.createObjectNode();
        if (we == null) return node;

        node.put("userId", we.getUser() != null ? we.getUser().getId() : null);
        node.put("companyCategoryId", we.getCompanyCategory() != null ? we.getCompanyCategory().getId() : null);
        node.put("companyNameSnapshot", we.getCompanyNameSnapshot());
        node.put("positionTitle", we.getPositionTitle());
        node.put("jobDescription", we.getJobDescription());
        if (we.getStartDate() != null) {
            node.put("startDate", we.getStartDate().toString());
        }
        if (we.getEndDate() != null) {
            node.put("endDate", we.getEndDate().toString());
        }
        node.put("isCurrentJob", we.getIsCurrentJob());
        node.put("achievements", we.getAchievements());
        node.put("version", we.getVersion());

        // --- BỔ SUNG TRƯỜNG XÁC MINH VÀO SNAPSHOT ---
        if (we.getVerificationStatus() != null) {
            node.put("verificationStatus", we.getVerificationStatus().name());
        }
        // ---------------------------------------------

        node.put("updatedAt", LocalDateTime.now().toString());
        node.put("updatedBy", CommonUtils.getCurrentUserName());
        return node;
    }


    @Override
    @Transactional
    public Integer addWorkExperience(WorkExperienceDTO.CreateWorkExperienceRequest request) {
        UserEntity user = userRepo.findById(request.userId())
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "User ID không tìm thấy: " + request.userId()));

        CompanyCategoryEntity companyCategory = companyCategoryRepo.findById(request.companyCategoryId())
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "CompanyCategory ID không tìm thấy: " + request.companyCategoryId()));

        WorkExperienceEntity workExperience = WorkExperienceEntity.builder()
                .user(user)
                .companyCategory(companyCategory)
                .companyNameSnapshot(request.companyNameSnapshot() != null ? request.companyNameSnapshot() : companyCategory.getCompanyName())
                .positionTitle(request.positionTitle())
                .jobDescription(request.jobDescription())
                .startDate(request.startDate())
                .endDate(request.endDate())
                .isCurrentJob(request.isCurrentJob() != null ? request.isCurrentJob() : false)
                .achievements(request.achievements())
                .createdAt(LocalDateTime.now())
                .createdBy(CommonUtils.getCurrentUserName())
                .updatedAt(LocalDateTime.now())
                .updatedBy(CommonUtils.getCurrentUserName())
                .isDeleted(false)
                .version(1)
                .history(CommonUtils.MAPPER.createArrayNode())
                .build();

        if (ownerPerm.canAutoVerify(user, "WORK_EXPERIENCE")) {
            workExperience.setVerificationStatus(VerificationStatusEnum.VERIFIED);
            workExperience.setVerifiedAt(LocalDateTime.now());
            workExperience.setVerifiedBy(CommonUtils.getCurrentUserName());
            workExperience.setVerificationNotes("Auto-verified by authorized user.");
        } else {
            workExperience.setVerificationStatus(VerificationStatusEnum.PENDING);
        }

        WorkExperienceEntity savedEntity = workExperienceRepo.save(workExperience);

        if (savedEntity.getVerificationStatus() == VerificationStatusEnum.PENDING) {
            createVerificationRequest(savedEntity.getUser(), savedEntity);
        }

        return savedEntity.getId();
    }

    @Override
    @Transactional
    public void updateWorkExperience(Integer workExperienceId, WorkExperienceDTO.UpdateWorkExperienceRequest request) {
        WorkExperienceEntity workExperience = workExperienceRepo.findById(workExperienceId)
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Không tìm thấy WorkExperience ID: " + workExperienceId));

        CompanyCategoryEntity companyCategory = companyCategoryRepo.findById(request.companyCategoryId())
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Không tìm thấy CompanyCategory ID: " + request.companyCategoryId()));

        // 1. Snapshot cũ vào history
        ObjectNode snapshot = toWorkExperienceSnapshot(workExperience);
        ArrayNode newHistory = CommonUtils.appendHistory(workExperience.getHistory(), snapshot);
        workExperience.setHistory(newHistory);

        // 2. Cập nhật fields
        workExperience.setCompanyCategory(companyCategory);
        workExperience.setCompanyNameSnapshot(request.companyNameSnapshot() != null ? request.companyNameSnapshot() : companyCategory.getCompanyName());
        workExperience.setPositionTitle(request.positionTitle());
        workExperience.setJobDescription(request.jobDescription());
        workExperience.setStartDate(request.startDate());
        workExperience.setEndDate(request.endDate());
        workExperience.setIsCurrentJob(request.isCurrentJob() != null ? request.isCurrentJob() : false);
        workExperience.setAchievements(request.achievements());
        workExperience.setUpdatedAt(LocalDateTime.now());
        workExperience.setUpdatedBy(CommonUtils.getCurrentUserName());

        if (ownerPerm.canAutoVerify(workExperience.getUser(), "WORK_EXPERIENCE")) {
            workExperience.setVerificationStatus(VerificationStatusEnum.VERIFIED);
            workExperience.setVerifiedAt(LocalDateTime.now());
            workExperience.setVerifiedBy(CommonUtils.getCurrentUserName());
            workExperience.setVerificationNotes("Auto-verified during update.");
        } else {
            workExperience.setVerificationStatus(VerificationStatusEnum.PENDING);
            workExperience.setVerifiedAt(null);
            workExperience.setVerifiedBy(null);
            workExperience.setVerificationNotes(null);
        }

        workExperienceRepo.save(workExperience);

        if (workExperience.getVerificationStatus() == VerificationStatusEnum.PENDING) {
            createVerificationRequest(workExperience.getUser(), workExperience);
        }
    }

    private void createVerificationRequest(UserEntity user, WorkExperienceEntity experience) {
        if (user.getDepartment() == null || user.getDepartment().getDepartmentHead() == null) {
            log.warn("Không thể tạo yêu cầu xác minh cho WorkExperience ID {} vì user {} chưa có Trưởng phòng.", experience.getId(), user.getUsername());
            return;
        }
        UserEntity approver = user.getDepartment().getDepartmentHead();

        ObjectNode payload = CommonUtils.MAPPER.createObjectNode();
        payload.put("entityType", "WorkExperience");
        payload.put("entityId", experience.getId());

        String description = String.format("Xác minh kinh nghiệm làm việc tại '%s' cho %s",
                experience.getCompanyNameSnapshot(),
                CommonUtil.generateFullName(user.getUserInfo()));

        ApprovalRequestEntity request = ApprovalRequestEntity.builder()
                .requestType("VERIFY_WORK_EXPERIENCE")
                .description(description)
                .status(0)
                .payload(payload)
                .payloadClassName(WorkExperienceEntity.class.getName())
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
    public void deleteWorkExperience(Integer workExperienceId) {
        WorkExperienceEntity workExperience = workExperienceRepo.findById(workExperienceId)
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Không tìm thấy WorkExperience ID: " + workExperienceId));

        ObjectNode snapshot = toWorkExperienceSnapshot(workExperience);
        ArrayNode newHistory = CommonUtils.appendHistory(workExperience.getHistory(), snapshot);
        workExperience.setHistory(newHistory);

        workExperience.setIsDeleted(true);
        workExperience.setUpdatedAt(LocalDateTime.now());
        workExperience.setUpdatedBy(CommonUtils.getCurrentUserName());

        workExperienceRepo.save(workExperience);
    }

    @Override
    public WorkExperienceDTO.WorkExperienceDetail getWorkExperienceDetail(Integer workExperienceId) {
        WorkExperienceEntity we = workExperienceRepo.findById(workExperienceId)
                .filter(entity -> !Boolean.TRUE.equals(entity.getIsDeleted()))
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Không tìm thấy WorkExperience ID: " + workExperienceId));

        UserEntity user = we.getUser();
        CompanyCategoryEntity cc = we.getCompanyCategory();

        return WorkExperienceDTO.WorkExperienceDetail.builder()
                .id(we.getId())
                .userId(user != null ? user.getId() : null)
                .userName(user != null ? user.getUsername() : null)
                .companyCategoryId(cc != null ? cc.getId() : null)
                .companyCategoryName(cc != null ? cc.getCompanyName() : null)
                .companyNameSnapshot(we.getCompanyNameSnapshot())
                .positionTitle(we.getPositionTitle())
                .jobDescription(we.getJobDescription())
                .startDate(we.getStartDate())
                .endDate(we.getEndDate())
                .isCurrentJob(we.getIsCurrentJob())
                .achievements(we.getAchievements())
                .createdAt(we.getCreatedAt())
                .createdBy(we.getCreatedBy())
                .updatedAt(we.getUpdatedAt())
                .updatedBy(we.getUpdatedBy())
                .version(we.getVersion())
                // --- TRẢ VỀ CÁC TRƯỜNG XÁC MINH ---
                .verificationStatus(we.getVerificationStatus())
                .verifiedBy(we.getVerifiedBy())
                .verifiedAt(we.getVerifiedAt())
                .verificationNotes(we.getVerificationNotes())
                // ------------------------------------
                .build();
    }

    @Override
    public PaginatedResponse<WorkExperienceDTO.WorkExperienceListItem> listWorkExperiencesByUser(
            Integer userId, int page, int size, String sortBy, String sortDir) {

        userRepo.findById(userId)
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Không tìm thấy User ID: " + userId));

        Sort sort = Sort.by(sortBy == null || sortBy.isBlank() ? "startDate" : sortBy);
        sort = "desc".equalsIgnoreCase(sortDir) ? sort.descending() : sort.ascending();

        Pageable pageable = PageRequest.of(page, size, sort);
        Page<WorkExperienceEntity> pageData = workExperienceRepo.findByUser_IdAndIsDeletedFalse(userId, pageable);

        var items = pageData.getContent().stream()
                .map(we -> WorkExperienceDTO.WorkExperienceListItem.builder()
                        .id(we.getId())
                        .companyNameSnapshot(we.getCompanyNameSnapshot())
                        .positionTitle(we.getPositionTitle())
                        .startDate(we.getStartDate())
                        .endDate(we.getEndDate())
                        .isCurrentJob(we.getIsCurrentJob())
                        // --- TRẢ VỀ TRẠNG THÁI XÁC MINH ---
                        .verificationStatus(we.getVerificationStatus())
                        // ------------------------------------
                        .build())
                .collect(Collectors.toList());

        return PaginatedResponse.<WorkExperienceDTO.WorkExperienceListItem>builder()
                .data(items)
                .currentPage(pageData.getNumber())
                .pageSize(pageData.getSize())
                .totalItems(pageData.getTotalElements())
                .totalPages(pageData.getTotalPages())
                .build();
    }
}