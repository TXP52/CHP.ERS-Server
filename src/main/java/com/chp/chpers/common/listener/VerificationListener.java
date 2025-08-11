package com.chp.chpers.common.listener;

import com.chp.chpers.common.constant.VerificationStatusEnum;
import com.chp.chpers.common.event.approval.ApprovalExecutedEvent;
import com.chp.chpers.common.event.approval.ApprovalRejectedEvent;
import com.chp.chpers.entity.*; // Thêm import
import com.chp.chpers.repository.*; // Thêm import
import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Component
@RequiredArgsConstructor
@Slf4j
public class VerificationListener {

    private final WorkExperienceRepository workExperienceRepo;
    private final UserInfoRepository userInfoRepo;
    private final ProjectParticipationRepository projectParticipationRepo; // Thêm dependency
    private final CertificateRepository certificateRepo; // Thêm dependency
    private final UserSkillRepository userSkillRepo; // Thêm dependency

    @Async
    @EventListener(ApprovalExecutedEvent.class)
    @Transactional
    public void handleVerificationApproval(ApprovalExecutedEvent event) {
        ApprovalRequestEntity request = event.getRequest();
        String type = request.getRequestType();

        if (type == null || !type.startsWith("VERIFY_")) {
            return;
        }

        JsonNode payload = request.getPayload();
        if (payload == null || !payload.has("entityId")) {
            log.error("Verification request {} is missing 'entityId' in payload.", request.getId());
            return;
        }
        Integer entityId = payload.get("entityId").asInt();
        log.info("Processing verification approval for request ID: {}, Type: {}, Entity ID: {}", request.getId(), type, entityId);

        switch (type) {
            case "VERIFY_WORK_EXPERIENCE":
                workExperienceRepo.findById(entityId).ifPresent(entity -> {
                    entity.setVerificationStatus(VerificationStatusEnum.VERIFIED);
                    entity.setVerifiedAt(LocalDateTime.now());
                    entity.setVerifiedBy(request.getProcessedByUsername());
                    entity.setVerificationNotes("Verified.");
                    workExperienceRepo.save(entity);
                    log.info("WorkExperience ID {} has been VERIFIED.", entityId);
                });
                break;
            case "VERIFY_USER_INFO":
                userInfoRepo.findById(entityId).ifPresent(entity -> {
                    entity.setVerificationStatus(VerificationStatusEnum.VERIFIED);
                    entity.setVerifiedAt(LocalDateTime.now());
                    entity.setVerifiedBy(request.getProcessedByUsername());
                    entity.setVerificationNotes("Verified.");
                    userInfoRepo.save(entity);
                    log.info("UserInfo ID {} has been VERIFIED.", entityId);
                });
                break;
            // <<< THÊM CÁC CASE MỚI >>>
            case "VERIFY_PROJECT_PARTICIPATION":
                projectParticipationRepo.findById(entityId).ifPresent(entity -> {
                    entity.setVerificationStatus(VerificationStatusEnum.VERIFIED);
                    entity.setVerifiedAt(LocalDateTime.now());
                    entity.setVerifiedBy(request.getProcessedByUsername());
                    entity.setVerificationNotes("Verified.");
                    projectParticipationRepo.save(entity);
                    log.info("ProjectParticipation ID {} has been VERIFIED.", entityId);
                });
                break;
            case "VERIFY_CERTIFICATE":
                certificateRepo.findById(entityId).ifPresent(entity -> {
                    entity.setVerificationStatus(VerificationStatusEnum.VERIFIED);
                    entity.setVerifiedAt(LocalDateTime.now());
                    entity.setVerifiedBy(request.getProcessedByUsername());
                    entity.setVerificationNotes("Verified.");
                    certificateRepo.save(entity);
                    log.info("Certificate ID {} has been VERIFIED.", entityId);
                });
                break;
            case "VERIFY_USER_SKILL":
                userSkillRepo.findById(entityId).ifPresent(entity -> {
                    entity.setVerificationStatus(VerificationStatusEnum.VERIFIED);
                    entity.setVerifiedAt(LocalDateTime.now());
                    entity.setVerifiedBy(request.getProcessedByUsername());
                    entity.setVerificationNotes("Verified.");
                    userSkillRepo.save(entity);
                    log.info("UserSkill ID {} has been VERIFIED.", entityId);
                });
                break;
            default:
                log.warn("Unhandled verification type: {}", type);
        }
    }

    @Async
    @EventListener(ApprovalRejectedEvent.class)
    @Transactional
    public void handleVerificationRejection(ApprovalRejectedEvent event) {
        ApprovalRequestEntity request = event.getRequest();
        String type = request.getRequestType();

        if (type == null || !type.startsWith("VERIFY_")) {
            return;
        }

        JsonNode payload = request.getPayload();
        if (payload == null || !payload.has("entityId")) {
            log.error("Verification request {} is missing 'entityId' in payload.", request.getId());
            return;
        }
        Integer entityId = payload.get("entityId").asInt();
        log.info("Processing verification rejection for request ID: {}, Type: {}, Entity ID: {}", request.getId(), type, entityId);

        switch (type) {
            case "VERIFY_WORK_EXPERIENCE":
                workExperienceRepo.findById(entityId).ifPresent(entity -> {
                    entity.setVerificationStatus(VerificationStatusEnum.REJECTED);
                    entity.setVerifiedAt(LocalDateTime.now());
                    entity.setVerifiedBy(request.getProcessedByUsername());
                    entity.setVerificationNotes(request.getNotes());
                    workExperienceRepo.save(entity);
                    log.info("WorkExperience ID {} has been REJECTED.", entityId);
                });
                break;
            case "VERIFY_USER_INFO":
                userInfoRepo.findById(entityId).ifPresent(entity -> {
                    entity.setVerificationStatus(VerificationStatusEnum.REJECTED);
                    entity.setVerifiedAt(LocalDateTime.now());
                    entity.setVerifiedBy(request.getProcessedByUsername());
                    entity.setVerificationNotes(request.getNotes());
                    userInfoRepo.save(entity);
                    log.info("UserInfo ID {} has been REJECTED.", entityId);
                });
                break;
            // <<< THÊM CÁC CASE MỚI >>>
            case "VERIFY_PROJECT_PARTICIPATION":
                projectParticipationRepo.findById(entityId).ifPresent(entity -> {
                    entity.setVerificationStatus(VerificationStatusEnum.REJECTED);
                    entity.setVerifiedAt(LocalDateTime.now());
                    entity.setVerifiedBy(request.getProcessedByUsername());
                    entity.setVerificationNotes(request.getNotes());
                    projectParticipationRepo.save(entity);
                    log.info("ProjectParticipation ID {} has been REJECTED.", entityId);
                });
                break;
            case "VERIFY_CERTIFICATE":
                certificateRepo.findById(entityId).ifPresent(entity -> {
                    entity.setVerificationStatus(VerificationStatusEnum.REJECTED);
                    entity.setVerifiedAt(LocalDateTime.now());
                    entity.setVerifiedBy(request.getProcessedByUsername());
                    entity.setVerificationNotes(request.getNotes());
                    certificateRepo.save(entity);
                    log.info("Certificate ID {} has been REJECTED.", entityId);
                });
                break;
            case "VERIFY_USER_SKILL":
                userSkillRepo.findById(entityId).ifPresent(entity -> {
                    entity.setVerificationStatus(VerificationStatusEnum.REJECTED);
                    entity.setVerifiedAt(LocalDateTime.now());
                    entity.setVerifiedBy(request.getProcessedByUsername());
                    entity.setVerificationNotes(request.getNotes());
                    userSkillRepo.save(entity);
                    log.info("UserSkill ID {} has been REJECTED.", entityId);
                });
                break;
            default:
                log.warn("Unhandled verification type: {}", type);
        }
    }
}