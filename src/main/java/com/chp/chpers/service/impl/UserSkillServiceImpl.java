// chp-cdc/chp-ers.server/CHP-CDC-CHP-ERS.Server-2d0c918971854b68040a8b3c006c6ac5787a7dc5/src/main/java/com/chp/chpers/service/impl/UserSkillServiceImpl.java
package com.chp.chpers.service.impl;

import com.chp.chpers.common.constant.ErrorEnum;
import com.chp.chpers.common.constant.VerificationStatusEnum;
import com.chp.chpers.common.event.notification.ApprovalRequestCreatedEvent;
import com.chp.chpers.common.exception.APIException;
import com.chp.chpers.common.util.CommonUtil;
import com.chp.chpers.config.security.authz.OwnerPermissionChecker;
import com.chp.chpers.dto.UserSkillDTO;
import com.chp.chpers.entity.ApprovalRequestEntity;
import com.chp.chpers.entity.UserEntity;
import com.chp.chpers.entity.UserSkillEntity;
import com.chp.chpers.entity.SkillEntity;
import com.chp.chpers.model.PaginatedResponse;
import com.chp.chpers.repository.ApprovalRequestRepository;
import com.chp.chpers.repository.UserRepository;
import com.chp.chpers.repository.UserSkillRepository;
import com.chp.chpers.repository.SkillRepository;
import com.chp.chpers.service.UserSkillService;
import com.chp.chpers.util.CommonUtils;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class UserSkillServiceImpl implements UserSkillService {

    private final UserSkillRepository userSkillRepo;
    private final UserRepository userRepo;
    private final SkillRepository skillRepo;
    private final ApplicationEventPublisher eventPublisher;
    private final ApprovalRequestRepository approvalRepo;
    private final OwnerPermissionChecker ownerPerm;

    // --- HÀM SNAPSHOT ĐÃ ĐƯỢC CẬP NHẬT ---
    private ObjectNode toUserSkillSnapshot(UserSkillEntity u) {
        ObjectNode n = CommonUtils.MAPPER.createObjectNode();
        if (u == null) return n;

        n.put("userId", u.getUser() != null ? u.getUser().getId() : null);
        n.put("skillId", u.getSkill() != null ? u.getSkill().getId() : null);
        n.put("description", u.getDescription() != null ? u.getDescription() : "");
        n.put("isVerified", Boolean.TRUE.equals(u.getIsVerified()));
        if (u.getVerificationStatus() != null) {
            n.put("verificationStatus", u.getVerificationStatus().name());
        }
        n.put("updatedAt", u.getUpdatedAt() != null ? u.getUpdatedAt().toString() : null);
        n.put("updatedBy", u.getUpdatedBy());
        n.put("version", u.getVersion() != null ? u.getVersion() : 0);
        return n;
    }

    @Override
    @Transactional
    public Integer addUserSkill(Integer userId, UserSkillDTO.CreateUSRequest dto) {
        UserEntity user = userRepo.findById(userId)
                .orElseThrow(() -> new APIException(
                        ErrorEnum.RESOURCE_NOT_FOUND,
                        "Không tìm thấy user ID " + userId
                ));

        SkillEntity skill = skillRepo.findById(dto.skillId())
                .orElseThrow(() -> new APIException(
                        ErrorEnum.RESOURCE_NOT_FOUND,
                        "Không tìm thấy skill ID " + dto.skillId()
                ));

        Optional<UserSkillEntity> existingUserSkillOpt = userSkillRepo.findByUser_IdAndSkill_Id(userId, dto.skillId());
        if (existingUserSkillOpt.isPresent()) {
            UserSkillEntity existing = existingUserSkillOpt.get();
            if (Boolean.TRUE.equals(existing.getIsDeleted())) {
                existing.setIsDeleted(false);
                existing.setDescription(dto.description());
                existing.setUpdatedAt(LocalDateTime.now());
                existing.setUpdatedBy(CommonUtils.getCurrentUserName());
                existing.setVerificationStatus(VerificationStatusEnum.PENDING);
                UserSkillEntity savedEntity = userSkillRepo.save(existing);
                createVerificationRequest(savedEntity.getUser(), savedEntity);
                return savedEntity.getId();
            } else {
                throw new APIException(
                        ErrorEnum.INVALID_REQUEST,
                        "Người dùng đã sở hữu kỹ năng này"
                );
            }
        }

        UserSkillEntity us = UserSkillEntity.builder()
                .user(user)
                .skill(skill)
                .description(dto.description())
                .createdAt(LocalDateTime.now())
                .createdBy(CommonUtils.getCurrentUserName())
                .updatedAt(LocalDateTime.now())
                .updatedBy(CommonUtils.getCurrentUserName())
                .isDeleted(false)
                .version(1)
                .history(CommonUtils.MAPPER.createArrayNode())
                .isVerified(false)
                .build();

        if (ownerPerm.canAutoVerify(user, "USER_SKILL")) {
            us.setVerificationStatus(VerificationStatusEnum.VERIFIED);
            us.setVerifiedAt(LocalDateTime.now());
            us.setVerifiedBy(CommonUtils.getCurrentUserName());
            us.setVerificationNotes("Auto-verified by authorized user.");
        } else {
            us.setVerificationStatus(VerificationStatusEnum.PENDING);
        }

        UserSkillEntity savedEntity = userSkillRepo.save(us);

        if (savedEntity.getVerificationStatus() == VerificationStatusEnum.PENDING) {
            createVerificationRequest(savedEntity.getUser(), savedEntity);
        }

        return savedEntity.getId();
    }

    @Override
    @Transactional
    public void updateUserSkill(Integer id, UserSkillDTO.UpdateUSRequest dto) {
        UserSkillEntity us = userSkillRepo.findById(id)
                .orElseThrow(() -> new APIException(
                        ErrorEnum.RESOURCE_NOT_FOUND,
                        "Không tìm thấy UserSkill ID " + id
                ));

        ObjectNode snap = toUserSkillSnapshot(us);
        ArrayNode newHistory = CommonUtils.appendHistory(us.getHistory(), snap);
        us.setHistory(newHistory);

        us.setDescription(dto.description());
        us.setUpdatedAt(LocalDateTime.now());
        us.setUpdatedBy(CommonUtils.getCurrentUserName());

        if (ownerPerm.canAutoVerify(us.getUser(), "USER_SKILL")) {
            us.setVerificationStatus(VerificationStatusEnum.VERIFIED);
            us.setVerifiedAt(LocalDateTime.now());
            us.setVerifiedBy(CommonUtils.getCurrentUserName());
            us.setVerificationNotes("Auto-verified by authorized user during update.");
        } else {
            us.setVerificationStatus(VerificationStatusEnum.PENDING);
            us.setVerifiedAt(null);
            us.setVerifiedBy(null);
            us.setVerificationNotes(null);
        }

        userSkillRepo.save(us);

        if (us.getVerificationStatus() == VerificationStatusEnum.PENDING) {
            createVerificationRequest(us.getUser(), us);
        }
    }

    @Override
    @Transactional
    public void removeUserSkill(Integer id) {
        UserSkillEntity us = userSkillRepo.findById(id)
                .orElseThrow(() -> new APIException(
                        ErrorEnum.RESOURCE_NOT_FOUND,
                        "Không tìm thấy UserSkill ID " + id
                ));
        us.setIsDeleted(true);
        us.setUpdatedAt(LocalDateTime.now());
        us.setUpdatedBy(CommonUtils.getCurrentUserName());
        userSkillRepo.save(us);
    }

    @Override
    public UserSkillDTO.USDetail getUserSkillDetail(Integer id) {
        UserSkillEntity us = userSkillRepo.findById(id)
                .orElseThrow(() -> new APIException(
                        ErrorEnum.RESOURCE_NOT_FOUND,
                        "Không tìm thấy UserSkill ID " + id
                ));

        return UserSkillDTO.USDetail.builder()
                .id(us.getId())
                .userId(us.getUser().getId())
                .skillId(us.getSkill().getId())
                .skillName(us.getSkill().getName())
                .isVerified(us.getIsVerified())
                .description(us.getDescription())
                // --- TRẢ VỀ CÁC TRƯỜNG XÁC MINH ---
                .verificationStatus(us.getVerificationStatus())
                .verifiedBy(us.getVerifiedBy())
                .verifiedAt(us.getVerifiedAt())
                .verificationNotes(us.getVerificationNotes())
                // ------------------------------------
                .createdAt(us.getCreatedAt())
                .createdBy(us.getCreatedBy())
                .updatedAt(us.getUpdatedAt())
                .updatedBy(us.getUpdatedBy())
                .build();
    }

    @Override
    public PaginatedResponse<UserSkillDTO.USListItem> listUserSkillsByUser(
            Integer userId, String search, String sortBy, String sortDir, int page, int size) {

        userRepo.findById(userId)
                .orElseThrow(() -> new APIException(
                        ErrorEnum.RESOURCE_NOT_FOUND,
                        "Không tìm thấy user ID " + userId
                ));

        Sort sort = Sort.by(sortBy == null || sortBy.isBlank() ? "skill.name" : sortBy);
        sort = "asc".equalsIgnoreCase(sortDir) ? sort.ascending() : sort.descending();

        Pageable pageable = PageRequest.of(page, size, sort);

        Page<UserSkillEntity> pageData =
                userSkillRepo.findByUser_IdAndIsDeletedFalseAndSkill_NameContainingIgnoreCase(
                        userId, search == null ? "" : search, pageable);

        var items = pageData.getContent().stream()
                .map(us -> UserSkillDTO.USListItem.builder()
                        .id(us.getId())
                        .skillId(us.getSkill().getId())
                        .skillName(us.getSkill().getName())
                        .isVerified(us.getIsVerified())
                        .description(us.getDescription())
                        // --- TRẢ VỀ TRẠNG THÁI XÁC MINH ---
                        .verificationStatus(us.getVerificationStatus())
                        // ------------------------------------
                        .build())
                .collect(Collectors.toList());

        return PaginatedResponse.<UserSkillDTO.USListItem>builder()
                .data(items)
                .currentPage(pageData.getNumber())
                .pageSize(pageData.getSize())
                .totalItems(pageData.getTotalElements())
                .totalPages(pageData.getTotalPages())
                .build();
    }

    private void createVerificationRequest(UserEntity user, UserSkillEntity userSkill) {
        if (user.getDepartment() == null || user.getDepartment().getDepartmentHead() == null) {
            return;
        }
        UserEntity approver = user.getDepartment().getDepartmentHead();

        ObjectNode payload = CommonUtils.MAPPER.createObjectNode();
        payload.put("entityType", "UserSkill");
        payload.put("entityId", userSkill.getId());

        String description = String.format("Xác minh kỹ năng '%s' cho %s",
                userSkill.getSkill().getName(),
                CommonUtil.generateFullName(user.getUserInfo()));

        ApprovalRequestEntity request = ApprovalRequestEntity.builder()
                .requestType("VERIFY_USER_SKILL")
                .description(description)
                .status(0)
                .payload(payload)
                .payloadClassName(UserSkillEntity.class.getName())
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
}