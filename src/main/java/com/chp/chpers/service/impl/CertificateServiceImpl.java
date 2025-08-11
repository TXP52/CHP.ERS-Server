package com.chp.chpers.service.impl;

import com.chp.chpers.common.constant.ErrorEnum;
import com.chp.chpers.common.constant.VerificationStatusEnum;
import com.chp.chpers.common.event.notification.ApprovalRequestCreatedEvent;
import com.chp.chpers.common.event.user.UserSkillVerifiedEvent;
import com.chp.chpers.common.exception.APIException;
import com.chp.chpers.config.approval.RequiresApproval;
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
import jakarta.persistence.criteria.Predicate;
import jakarta.transaction.Transactional;
import org.checkerframework.checker.units.qual.A;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;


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
        // --- BƯỚC 1: TÌM ENTITY VÀ TẠO SNAPSHOT LỊCH SỬ ---
        CertificateEntity cert = certificateRepo.findById(id)
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Certificate ID không tìm thấy: " + id));

        ObjectNode snap = CommonUtils.toCertificateSnapshot(cert);
        ArrayNode newHistory = CommonUtils.appendHistory(cert.getHistory(), snap);
        cert.setHistory(newHistory);

        // --- BƯỚC 2: CẬP NHẬT CÁC TRƯỜNG THÔNG TIN CƠ BẢN ---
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

        // --- BƯỚC 3: CẬP NHẬT CÁC MỐI QUAN HỆ (TAGS VÀ SKILLS) ---
        // Cập nhật Tags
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

        // Cập nhật các kỹ năng được xác thực (validated skills)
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

                // Cập nhật cờ isVerified cho kỹ năng và phát sự kiện
                if (!Boolean.TRUE.equals(userSkill.getIsVerified())) {
                    userSkill.setIsVerified(true);
                    userSkillRepo.save(userSkill);
                    eventPublisher.publishEvent(new UserSkillVerifiedEvent(this, userSkill.getId(), CommonUtils.getCurrentUserName()));
                }
            }
        }

        // --- BƯỚC 4: XỬ LÝ TRẠNG THÁI XÁC MINH (VERIFICATION) ---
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

        // --- BƯỚC 5: LƯU THAY ĐỔI VÀ TẠO YÊU CẦU XÁC MINH (NẾU CẦN) ---
        certificateRepo.save(cert);

        if (cert.getVerificationStatus() == VerificationStatusEnum.PENDING) {
            createVerificationRequest(cert.getUser(), cert);
        }

        // --- BƯỚC 6: XỬ LÝ UPLOAD FILE BẤT ĐỒNG BỘ (NẾU CÓ) ---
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
        CertificateStandardEntity standard = cert.getStandard();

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
                .build();
    }

    @Override
    @Transactional
    public void deleteCertificate(Integer id) {
        CertificateEntity cert = certificateRepo.findById(id)
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Certificate ID không tìm thấy: " + id));

        ObjectNode snap = CommonUtils.toCertificateSnapshot(cert);
        ArrayNode newHistory = CommonUtils.appendHistory(cert.getHistory(), snap);
        cert.setHistory(newHistory);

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
                .map(c -> {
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
                            .build();
                })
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

        userRepo.findById(userId)
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "User ID không tìm thấy: " + userId));

        Sort sort = Sort.by(sortBy == null || sortBy.isBlank() ? "issueDate" : sortBy);
        sort = "desc".equalsIgnoreCase(sortDir) ? sort.descending() : sort.ascending();
        Pageable pageable = PageRequest.of(page, size, sort);

        Page<CertificateEntity> pageData = certificateRepo.findByUser_IdAndIsDeletedFalse(userId, pageable);

        List<CertificateDTO.CertificateListItem> items = pageData.getContent().stream()
                .map(c -> {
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
                            .build();
                })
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
            Integer userId, String searchTerm, String sortBy, String sortDir, int page, int size) {

        userRepo.findById(userId)
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "User ID không tìm thấy: " + userId));

        Sort sort = Sort.by(sortBy == null || sortBy.isBlank() ? "issueDate" : sortBy);
        sort = "desc".equalsIgnoreCase(sortDir) ? sort.descending() : sort.ascending();
        Pageable pageable = PageRequest.of(page, size, sort);

        // Xây dựng Specification (ĐÃ SỬA LỖI)
        Specification<CertificateEntity> spec = (root, query, criteriaBuilder) -> {
            List<Predicate> predicates = new ArrayList<>();

            // Điều kiện mặc định: đúng user và chưa bị xóa
            predicates.add(criteriaBuilder.equal(root.get("user").get("id"), userId));
            predicates.add(criteriaBuilder.equal(root.get("isDeleted"), false));

            // Nếu có searchTerm, thêm điều kiện tìm kiếm
            if (StringUtils.hasText(searchTerm)) {
                String pattern = "%" + searchTerm.toLowerCase() + "%";
                // Tìm kiếm theo tên chứng chỉ (name) HOẶC nơi cấp (institution)
                Predicate searchPredicate = criteriaBuilder.or(
                        criteriaBuilder.like(criteriaBuilder.lower(root.get("name")), pattern),
                        criteriaBuilder.like(criteriaBuilder.lower(root.get("institution")), pattern)
                );
                predicates.add(searchPredicate);
            }

            // Kết hợp tất cả các điều kiện bằng phép AND
            return criteriaBuilder.and(predicates.toArray(new Predicate[0]));
        };

        // Gọi findAll với spec (đã đúng)
        Page<CertificateEntity> pageData = certificateRepo.findAll(spec, pageable);

        // Phần còn lại của logic không thay đổi
        List<CertificateDTO.CertificateListItem> items = pageData.getContent().stream()
                .map(c -> {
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
                            .build();
                })
                .collect(Collectors.toList());

        return PaginatedResponse.<CertificateDTO.CertificateListItem>builder()
                .data(items)
                .currentPage(pageData.getNumber())
                .pageSize(pageData.getSize())
                .totalItems(pageData.getTotalElements())
                .totalPages(pageData.getTotalPages())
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

        ApprovalRequestEntity request = ApprovalRequestEntity.builder()
                .requestType("VERIFY_CERTIFICATE")
                .description("Yêu cầu xác minh chứng chỉ '" + certificate.getName() + "' cho " + user.getUsername())
                .status(0) // PENDING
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