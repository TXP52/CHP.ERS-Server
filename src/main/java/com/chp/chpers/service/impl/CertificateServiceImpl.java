// chp-cdc/chp-ers.server/CHP-CDC-CHP-ERS.Server-2d0c918971854b68040a8b3c006c6ac5787a7dc5/src/main/java/com/chp/chpers/service/impl/CertificateServiceImpl.java
package com.chp.chpers.service.impl;

import com.chp.chpers.common.constant.ErrorEnum;
import com.chp.chpers.common.constant.VerificationStatusEnum;
import com.chp.chpers.common.event.notification.ApprovalRequestCreatedEvent;
import com.chp.chpers.common.event.user.UserSkillVerifiedEvent;
import com.chp.chpers.common.exception.APIException;
import com.chp.chpers.common.util.CommonUtil;
import com.chp.chpers.config.security.authz.OwnerPermissionChecker;
import com.chp.chpers.dto.CertificateDTO;
import com.chp.chpers.dto.CertificateTagDTO;
import com.chp.chpers.dto.UserSkillDTO;
import com.chp.chpers.entity.*;
import com.chp.chpers.model.PaginatedResponse;
import com.chp.chpers.repository.*;
import com.chp.chpers.service.AsyncFileService;
import com.chp.chpers.service.CertificateService;
import com.chp.chpers.util.CommonUtils;
import com.chp.chpers.util.FileLocationHelper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import jakarta.transaction.Transactional;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;
import jakarta.persistence.criteria.Predicate;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.stream.Collectors;

@Service
public class CertificateServiceImpl implements CertificateService {

    private final CertificateRepository certificateRepo;
    private final UserRepository userRepo;
    private final CertificateStandardRepository standardRepo;
    private final CertificateTagRepository tagRepo;
    private final UserSkillRepository userSkillRepo;
    private final UserCertificateValidatesUserSkillRepository userCertValidatesSkillRepo;
    private final AsyncFileService asyncFileService;
    private final BiConsumer<Integer, String> certificateFileUpdater;
    private final FileLocationHelper fileLocationHelper;
    private final ApplicationEventPublisher eventPublisher;
    private final ApprovalRequestRepository approvalRepo;
    private final OwnerPermissionChecker ownerPerm;

    public CertificateServiceImpl(
            CertificateRepository certificateRepo,
            UserRepository userRepo,
            CertificateStandardRepository standardRepo,
            CertificateTagRepository tagRepo,
            UserSkillRepository userSkillRepo,
            UserCertificateValidatesUserSkillRepository userCertValidatesSkillRepo,
            AsyncFileService asyncFileService,
            FileLocationHelper fileLocationHelper, ApplicationEventPublisher eventPublisher,
            ApprovalRequestRepository approvalRepo,
            OwnerPermissionChecker ownerPerm) {

        this.ownerPerm = ownerPerm;
        this.certificateRepo = certificateRepo;
        this.userRepo = userRepo;
        this.standardRepo = standardRepo;
        this.tagRepo = tagRepo;
        this.userSkillRepo = userSkillRepo;
        this.userCertValidatesSkillRepo = userCertValidatesSkillRepo;
        this.asyncFileService = asyncFileService;
        this.fileLocationHelper = fileLocationHelper;
        this.eventPublisher = eventPublisher;
        this.approvalRepo = approvalRepo;

        this.certificateFileUpdater = (certId, fileUrl) -> {
            this.certificateRepo.findById(certId).ifPresent(cert -> {
                cert.setFileUrl(fileUrl);
                this.certificateRepo.save(cert);
            });
        };
    }

    // --- HÀM SNAPSHOT ĐÃ ĐƯỢC CẬP NHẬT ---
    private ObjectNode toCertificateSnapshot(CertificateEntity c) {
        ObjectNode n = CommonUtils.MAPPER.createObjectNode();
        if (c == null) return n;

        n.put("certificateId", c.getId());
        n.put("userId", c.getUser() != null ? c.getUser().getId() : null);

        if (c.getStandard() != null) {
            n.put("certificateStandardId", c.getStandard().getId());
            n.put("certificateStandardName", c.getStandard().getName());
        } else {
            n.putNull("certificateStandardId");
            n.putNull("certificateStandardName");
        }

        n.put("certificateType", c.getCertificateType() != null ? c.getCertificateType().name() : null);
        n.put("name", c.getName());
        n.put("institution", c.getInstitution() != null ? c.getInstitution() : "");

        n.put("major", c.getMajor());
        n.put("rank", c.getRank());

        n.put("issueDate", c.getIssueDate() != null ? c.getIssueDate().toString() : null);
        n.put("expiryDate", c.getExpiryDate() != null ? c.getExpiryDate().toString() : null);

        // --- BỔ SUNG TRƯỜNG XÁC MINH VÀO SNAPSHOT ---
        if (c.getVerificationStatus() != null) {
            n.put("verificationStatus", c.getVerificationStatus().name());
        }
        // ---------------------------------------------

        if (c.getTags() != null && !c.getTags().isEmpty()) {
            ArrayNode tagNodes = CommonUtils.MAPPER.createArrayNode();
            c.getTags().forEach(tag -> {
                ObjectNode tagNode = CommonUtils.MAPPER.createObjectNode();
                tagNode.put("id", tag.getId());
                tagNode.put("name", tag.getName());
                tagNodes.add(tagNode);
            });
            n.set("tags", tagNodes);
        }

        if (c.getValidatedUserSkills() != null && !c.getValidatedUserSkills().isEmpty()) {
            ArrayNode validatedSkillNodes = CommonUtils.MAPPER.createArrayNode();
            c.getValidatedUserSkills().forEach(link -> {
                if (link.getUserSkill() != null) {
                    ObjectNode skillLinkNode = CommonUtils.MAPPER.createObjectNode();
                    skillLinkNode.put("userCertificateValidatesUserSkillId", link.getId());
                    skillLinkNode.put("userSkillId", link.getUserSkill().getId());
                    if (link.getUserSkill().getSkill() != null) {
                        skillLinkNode.put("skillName", link.getUserSkill().getSkill().getName());
                    }
                    skillLinkNode.put("validationDescription", link.getValidationDescription());
                    validatedSkillNodes.add(skillLinkNode);
                }
            });
            n.set("validatedUserSkills", validatedSkillNodes);
        }

        n.put("createdAt", c.getCreatedAt() != null ? c.getCreatedAt().toString() : null);
        n.put("createdBy", c.getCreatedBy());
        n.put("updatedAt", c.getUpdatedAt() != null ? c.getUpdatedAt().toString() : null);
        n.put("updatedBy", c.getUpdatedBy());
        n.put("version", c.getVersion() != null ? c.getVersion() : 0);
        n.put("isDeleted", Boolean.TRUE.equals(c.getIsDeleted()));
        return n;
    }


    @Override
    @Transactional
    public Integer createCertificate(CertificateDTO.CreateCertificateRequest dto, MultipartFile file) {
        UserEntity user = userRepo.findById(dto.userId())
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "User ID không tìm thấy: " + dto.userId()));

        CertificateEntity cert = CertificateEntity.builder()
                .user(user)
                .certificateType(dto.certificateType())
                .name(dto.name())
                .institution(dto.institution())
                .major(dto.major())
                .rank(dto.rank())
                .issueDate(dto.issueDate())
                .expiryDate(dto.expiryDate())
                .createdAt(LocalDateTime.now())
                .createdBy(CommonUtils.getCurrentUserName())
                .isDeleted(false)
                .version(1)
                .history(CommonUtils.MAPPER.createArrayNode())
                .tags(new HashSet<>())
                .validatedUserSkills(new HashSet<>())
                .build();

        if ((file == null || file.isEmpty()) && dto.fileUrl() != null && !dto.fileUrl().isBlank()) {
            cert.setFileUrl(dto.fileUrl());
        }

        if (dto.tagNames() != null && !dto.tagNames().isEmpty()) {
            Set<CertificateTagEntity> tagsToAssociate = new HashSet<>();
            for (String tagName : dto.tagNames()) {
                CertificateTagEntity tag = tagRepo.findByNameIgnoreCase(tagName)
                        .orElseGet(() -> tagRepo.save(CertificateTagEntity.builder().name(tagName).createdAt(LocalDateTime.now()).createdBy(CommonUtils.getCurrentUserName()).build()));
                tagsToAssociate.add(tag);
            }
            cert.setTags(tagsToAssociate);
        }

        if (ownerPerm.canAutoVerify(user, "CERTIFICATE")) {
            cert.setVerificationStatus(VerificationStatusEnum.VERIFIED);
            cert.setVerifiedAt(LocalDateTime.now());
            cert.setVerifiedBy(CommonUtils.getCurrentUserName());
            cert.setVerificationNotes("Auto-verified by authorized user.");
        } else {
            cert.setVerificationStatus(VerificationStatusEnum.PENDING);
        }

        CertificateEntity savedCert = certificateRepo.save(cert);

        if (savedCert.getVerificationStatus() == VerificationStatusEnum.PENDING) {
            createVerificationRequest(savedCert.getUser(), savedCert);
        }

        if (file != null && !file.isEmpty()) {
            try {
                byte[] fileContent = file.getBytes();
                String contentType = file.getContentType();
                String destinationPath = fileLocationHelper.generateDestinationPath("users", user.getId(), user.getUsername(), "certificates");
                String newFileName = fileLocationHelper.generateNewFileName("CERT", savedCert.getId(), dto.name(), file);

                asyncFileService.uploadAndAssociateFile(
                        fileContent, newFileName, contentType, destinationPath,
                        savedCert.getId(), certificateFileUpdater
                );
            } catch (IOException e) {
                throw new APIException(ErrorEnum.STORAGE_ERROR, "Lỗi khi đọc nội dung file: " + e.getMessage());
            }
        }
        return savedCert.getId();
    }

    @Override
    @Transactional
    public void updateCertificate(Integer id, CertificateDTO.UpdateCertificateRequest dto, MultipartFile file) {
        CertificateEntity cert = certificateRepo.findById(id)
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Certificate ID không tìm thấy: " + id));

        ObjectNode snap = toCertificateSnapshot(cert);
        ArrayNode newHistory = CommonUtils.appendHistory(cert.getHistory(), snap);
        cert.setHistory(newHistory);

        cert.setCertificateType(dto.certificateType());
        cert.setName(dto.name());
        cert.setInstitution(dto.institution());
        cert.setMajor(dto.major());
        cert.setRank(dto.rank());
        cert.setIssueDate(dto.issueDate());
        cert.setExpiryDate(dto.expiryDate());
        cert.setUpdatedAt(LocalDateTime.now());
        cert.setUpdatedBy(CommonUtils.getCurrentUserName());

        if (file == null || file.isEmpty()) {
            cert.setFileUrl(dto.fileUrl());
        }

        cert.getTags().clear();
        if (dto.tagNames() != null && !dto.tagNames().isEmpty()) {
            Set<CertificateTagEntity> tagsToAssociate = new HashSet<>();
            for (String tagName : dto.tagNames()) {
                CertificateTagEntity tag = tagRepo.findByNameIgnoreCase(tagName)
                        .orElseGet(() -> tagRepo.save(CertificateTagEntity.builder().name(tagName).createdAt(LocalDateTime.now()).createdBy(CommonUtils.getCurrentUserName()).build()));
                tagsToAssociate.add(tag);
            }
            cert.setTags(tagsToAssociate);
        }

        userCertValidatesSkillRepo.deleteByUserCertificateId(cert.getId());
        if (dto.validatedUserSkillIds() != null && !dto.validatedUserSkillIds().isEmpty()) {
            for (Integer userSkillId : dto.validatedUserSkillIds()) {
                UserSkillEntity userSkill = userSkillRepo.findById(userSkillId)
                        .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "UserSkill ID không tìm thấy: " + userSkillId));
                if (!userSkill.getUser().getId().equals(cert.getUser().getId())) {
                    throw new APIException(ErrorEnum.INVALID_REQUEST, "UserSkill ID " + userSkillId + " không thuộc về user của chứng chỉ.");
                }

                userCertValidatesSkillRepo.save(UserCertificateValidatesUserSkill.builder()
                        .userCertificate(cert)
                        .userSkill(userSkill)
                        .createdAt(LocalDateTime.now())
                        .createdBy(CommonUtils.getCurrentUserName())
                        .build());

                if (!Boolean.TRUE.equals(userSkill.getIsVerified())) {
                    userSkill.setIsVerified(true);
                    userSkillRepo.save(userSkill);
                    eventPublisher.publishEvent(new UserSkillVerifiedEvent(this, userSkill.getId(), CommonUtils.getCurrentUserName()));
                }
            }
        }

        if (ownerPerm.canAutoVerify(cert.getUser(), "CERTIFICATE")) {
            cert.setVerificationStatus(VerificationStatusEnum.VERIFIED);
            cert.setVerifiedAt(LocalDateTime.now());
            cert.setVerifiedBy(CommonUtils.getCurrentUserName());
            cert.setVerificationNotes("Auto-verified by authorized user during update.");
        } else {
            cert.setVerificationStatus(VerificationStatusEnum.PENDING);
            cert.setVerifiedAt(null);
            cert.setVerifiedBy(null);
            cert.setVerificationNotes(null);
        }

        certificateRepo.save(cert);

        if (cert.getVerificationStatus() == VerificationStatusEnum.PENDING) {
            createVerificationRequest(cert.getUser(), cert);
        }

        if (file != null && !file.isEmpty()) {
            try {
                byte[] fileContent = file.getBytes();
                String contentType = file.getContentType();
                String destinationPath = fileLocationHelper.generateDestinationPath("users", cert.getUser().getId(), cert.getUser().getUsername(), "certificates");
                String newFileName = fileLocationHelper.generateNewFileName("CERT", cert.getId(), dto.name(), file);
                asyncFileService.uploadAndAssociateFile(
                        fileContent, newFileName, contentType, destinationPath,
                        cert.getId(), certificateFileUpdater
                );
            } catch (IOException e) {
                throw new APIException(ErrorEnum.STORAGE_ERROR, "Lỗi khi đọc nội dung file: " + e.getMessage());
            }
        }
    }

    @Override
    @Transactional
    public CertificateDTO.CertificateDetail getCertificateDetail(Integer id) {
        CertificateEntity cert = certificateRepo.findByIdAndIsDeletedFalse(id)
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Certificate ID không tìm thấy hoặc đã bị xóa: " + id));

        UserEntity user = cert.getUser();

        Set<CertificateTagDTO.TagListItem> tagItems = cert.getTags().stream()
                .map(tag -> CertificateTagDTO.TagListItem.builder().id(tag.getId()).name(tag.getName()).description(tag.getDescription()).build())
                .collect(Collectors.toSet());

        List<UserCertificateValidatesUserSkill> validationLinks = userCertValidatesSkillRepo.findByUserCertificate_Id(cert.getId());
        Set<UserSkillDTO.USListItem> validatedUserSkillItems = validationLinks.stream()
                .map(link -> {
                    UserSkillEntity us = link.getUserSkill();
                    return UserSkillDTO.USListItem.builder()
                            .id(us.getId())
                            .skillId(us.getSkill().getId())
                            .skillName(us.getSkill().getName())
                            .isVerified(us.getIsVerified())
                            .description(us.getDescription())
                            .verificationStatus(us.getVerificationStatus())
                            .build();
                })
                .collect(Collectors.toSet());

        return CertificateDTO.CertificateDetail.builder()
                .id(cert.getId())
                .userId(user.getId())
                .userName(user.getUsername())
                .certificateType(cert.getCertificateType())
                .name(cert.getName())
                .institution(cert.getInstitution())
                .major(cert.getMajor())
                .rank(cert.getRank())
                .issueDate(cert.getIssueDate())
                .expiryDate(cert.getExpiryDate())
                .tags(tagItems)
                .validatedUserSkills(validatedUserSkillItems)
                .createdAt(cert.getCreatedAt())
                .createdBy(cert.getCreatedBy())
                .updatedAt(cert.getUpdatedAt())
                .updatedBy(cert.getUpdatedBy())
                .version(cert.getVersion())
                .isDeleted(cert.getIsDeleted())
                .fileUrl(cert.getFileUrl())
                // --- TRẢ VỀ CÁC TRƯỜNG XÁC MINH ---
                .verificationStatus(cert.getVerificationStatus())
                .verifiedBy(cert.getVerifiedBy())
                .verifiedAt(cert.getVerifiedAt())
                .verificationNotes(cert.getVerificationNotes())
                // ------------------------------------
                .build();
    }

    @Override
    @Transactional
    public void deleteCertificate(Integer id) {
        CertificateEntity cert = certificateRepo.findById(id)
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Certificate ID không tìm thấy: " + id));


        ObjectNode snap = toCertificateSnapshot(cert);
        ArrayNode newHistory = CommonUtils.appendHistory(cert.getHistory(), snap);
        cert.setHistory(newHistory);

        cert.getTags().clear();

        userCertValidatesSkillRepo.deleteByUserCertificateId(cert.getId());

        cert.setIsDeleted(true);
        cert.setUpdatedAt(LocalDateTime.now());
        cert.setUpdatedBy(CommonUtils.getCurrentUserName());
        certificateRepo.save(cert);

    }


    @Override
    @Transactional
    public PaginatedResponse<CertificateDTO.CertificateListItem> listCertificatesByUserSkill(
            Integer userSkillId, String sortBy, String sortDir, int page, int size) {

        userSkillRepo.findById(userSkillId)
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "UserSkill ID không tìm thấy: " + userSkillId));

        String effectiveSortBy = "userCertificate.issueDate";
        if ("name".equalsIgnoreCase(sortBy)) {
            effectiveSortBy = "userCertificate.name";
        } else if ("type".equalsIgnoreCase(sortBy)) {
            effectiveSortBy = "userCertificate.certificateType";
        }

        Sort sort = Sort.by(effectiveSortBy);
        sort = "desc".equalsIgnoreCase(sortDir) ? sort.descending() : sort.ascending();
        Pageable pageable = PageRequest.of(page, size, sort);

        Page<CertificateEntity> pageData = certificateRepo.findByUserSkillIdViaValidationLink(userSkillId, pageable);

        List<CertificateDTO.CertificateListItem> items = pageData.getContent().stream()
                .map(this::mapEntityToListItem)
                .collect(Collectors.toList());

        return PaginatedResponse.<CertificateDTO.CertificateListItem>builder()
                .data(items)
                .currentPage(pageData.getNumber())
                .pageSize(pageData.getSize())
                .totalItems(pageData.getTotalElements())
                .totalPages(pageData.getTotalPages())
                .build();
    }

    @Override
    @Transactional
    public PaginatedResponse<CertificateDTO.CertificateListItem> listCertificatesByUser(
            Integer userId, String sortBy, String sortDir, int page, int size) {
        return listCertificatesByUser(userId, null, sortBy, sortDir, page, size);
    }

    @Override
    @Transactional
    public PaginatedResponse<CertificateDTO.CertificateListItem> listCertificatesByUser(
            Integer userId, String searchTerm, String sortBy, String sortDir, int page, int size) {

        userRepo.findById(userId)
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "User ID không tìm thấy: " + userId));

        Sort sort = Sort.by(sortBy == null || sortBy.isBlank() ? "issueDate" : sortBy);
        sort = "desc".equalsIgnoreCase(sortDir) ? sort.descending() : sort.ascending();
        Pageable pageable = PageRequest.of(page, size, sort);

        Specification<CertificateEntity> spec = (root, query, criteriaBuilder) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(criteriaBuilder.equal(root.get("user").get("id"), userId));
            predicates.add(criteriaBuilder.equal(root.get("isDeleted"), false));

            if (StringUtils.hasText(searchTerm)) {
                String pattern = "%" + searchTerm.toLowerCase() + "%";
                predicates.add(criteriaBuilder.or(
                        criteriaBuilder.like(criteriaBuilder.lower(root.get("name")), pattern),
                        criteriaBuilder.like(criteriaBuilder.lower(root.get("institution")), pattern)
                ));
            }
            return criteriaBuilder.and(predicates.toArray(new Predicate[0]));
        };

        Page<CertificateEntity> pageData = certificateRepo.findAll(spec, pageable);

        List<CertificateDTO.CertificateListItem> items = pageData.getContent().stream()
                .map(this::mapEntityToListItem)
                .collect(Collectors.toList());

        return PaginatedResponse.<CertificateDTO.CertificateListItem>builder()
                .data(items)
                .currentPage(pageData.getNumber())
                .pageSize(pageData.getSize())
                .totalItems(pageData.getTotalElements())
                .totalPages(pageData.getTotalPages())
                .build();
    }

    // --- HÀM HELPER MỚI ĐỂ MAP ENTITY -> LISTITEM DTO ---
    private CertificateDTO.CertificateListItem mapEntityToListItem(CertificateEntity c) {
        String standardName = c.getStandard() != null ? c.getStandard().getName() : null;
        return CertificateDTO.CertificateListItem.builder()
                .id(c.getId())
                .name(c.getName())
                .standardName(standardName)
                .certificateType(c.getCertificateType())
                .institution(c.getInstitution())
                .issueDate(c.getIssueDate())
                .expiryDate(c.getExpiryDate())
                .isDeleted(c.getIsDeleted())
                .verificationStatus(c.getVerificationStatus())
                .build();
    }


    @Scheduled(cron = "0 30 8 * * *")
    @Transactional
    public void checkAndNotifyExpiringCertificates() {
        LocalDate today = LocalDate.now();
        LocalDate thirtyDaysFromNow = today.plusDays(30);
        List<CertificateEntity> expiringCertificates = certificateRepo.findCertificatesExpiringBetween(today, thirtyDaysFromNow);

        for (CertificateEntity certificate : expiringCertificates) {
            long daysUntilExpiry = ChronoUnit.DAYS.between(today, certificate.getExpiryDate());
            if (daysUntilExpiry == 30 || daysUntilExpiry == 7) {
                eventPublisher.publishEvent(new com.chp.chpers.common.event.user.CertificateExpiringEvent(this, certificate.getId(), daysUntilExpiry));
            }
        }
    }

    private void createVerificationRequest(UserEntity user, CertificateEntity certificate) {
        if (user.getDepartment() == null || user.getDepartment().getDepartmentHead() == null) {
            return;
        }
        UserEntity approver = user.getDepartment().getDepartmentHead();

        ObjectNode payload = CommonUtils.MAPPER.createObjectNode();
        payload.put("entityType", "Certificate");
        payload.put("entityId", certificate.getId());

        String description = String.format("Xác minh chứng chỉ '%s' cho %s",
                certificate.getName(),
                user.getUsername());

        ApprovalRequestEntity request = ApprovalRequestEntity.builder()
                .requestType("VERIFY_CERTIFICATE")
                .description(description)
                .status(0)
                .payload(payload)
                .payloadClassName(CertificateEntity.class.getName())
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