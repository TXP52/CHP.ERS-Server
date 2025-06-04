package com.chp.chpers.service.impl;

import com.chp.chpers.common.constant.ErrorEnum; //
import com.chp.chpers.common.exception.APIException; //
import com.chp.chpers.dto.CertificateDTO; //
import com.chp.chpers.dto.CertificateTagDTO;
import com.chp.chpers.dto.UserSkillDTO;
import com.chp.chpers.entity.*; //
import com.chp.chpers.model.PaginatedResponse; //
import com.chp.chpers.repository.*; //
import com.chp.chpers.service.CertificateService; //
import com.chp.chpers.util.CommonUtils; //
import com.fasterxml.jackson.databind.node.ArrayNode; //
import com.fasterxml.jackson.databind.node.ObjectNode; //
import jakarta.transaction.Transactional; //
import lombok.RequiredArgsConstructor; //
import org.springframework.data.domain.Page; //
import org.springframework.data.domain.PageRequest; //
import org.springframework.data.domain.Pageable; //
import org.springframework.data.domain.Sort; //
import org.springframework.stereotype.Service; //

import java.time.LocalDateTime; //
import java.util.HashSet; //
import java.util.List; //
import java.util.Set; //
import java.util.stream.Collectors; //

@Service
@RequiredArgsConstructor
public class CertificateServiceImpl implements CertificateService {

    private final CertificateRepository certificateRepo;
    private final UserRepository userRepo;
    private final CertificateTemplateRepository templateRepo;
    private final CertificateTagRepository tagRepo;
    private final UserSkillRepository userSkillRepo;
    private final UserCertificateValidatesUserSkillRepository userCertValidatesSkillRepo;
    // Removed SkillRepository as it's accessed via UserSkill -> Skill

    @Override
    @Transactional
    public Integer createCertificate(CertificateDTO.CreateCertificateRequest dto) {
        UserEntity user = userRepo.findById(dto.userId())
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "User ID không tìm thấy: " + dto.userId())); //

        CertificateTemplateEntity template = null;
        if (dto.certificateTemplateId() != null) {
            template = templateRepo.findById(dto.certificateTemplateId())
                    .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Certificate Template ID không tìm thấy: " + dto.certificateTemplateId())); //
        }

        CertificateEntity cert = CertificateEntity.builder()
                .user(user)
                .template(template)
                .certificateType(template != null && template.getDefaultCertificateType() != null ? template.getDefaultCertificateType() : dto.certificateType())
                .name(dto.name())
                .institution(dto.institution() != null ? dto.institution() : (template != null ? template.getIssuingOrganization() : null))
                .issueDate(dto.issueDate())
                .expiryDate(dto.expiryDate())
                .createdAt(LocalDateTime.now()) //
                .createdBy(CommonUtils.getCurrentUserName()) //
                .updatedAt(LocalDateTime.now()) //
                .updatedBy(CommonUtils.getCurrentUserName()) //
                .isDeleted(false) //
                .version(1) //
                .history(CommonUtils.MAPPER.createArrayNode()) //
                .tags(new HashSet<>())
                .validatedUserSkills(new HashSet<>())
                .build();

        // Process Tags
        if (dto.tagNames() != null && !dto.tagNames().isEmpty()) {
            Set<CertificateTagEntity> tagsToAssociate = new HashSet<>();
            for (String tagName : dto.tagNames()) {
                CertificateTagEntity tag = tagRepo.findByNameIgnoreCase(tagName)
                        .orElseGet(() -> {
                            CertificateTagEntity newTag = CertificateTagEntity.builder()
                                    .name(tagName)
                                    .createdAt(LocalDateTime.now())
                                    .createdBy(CommonUtils.getCurrentUserName())
                                    .build();
                            return tagRepo.save(newTag);
                        });
                tagsToAssociate.add(tag);
            }
            cert.setTags(tagsToAssociate);
        }

        CertificateEntity savedCert = certificateRepo.save(cert);

        // Process UserSkill validations
        if (dto.validatedUserSkillIds() != null && !dto.validatedUserSkillIds().isEmpty()) {
            for (Integer userSkillId : dto.validatedUserSkillIds()) {
                UserSkillEntity userSkill = userSkillRepo.findById(userSkillId)
                        .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "UserSkill ID không tìm thấy: " + userSkillId + " cho user " + user.getUsername())); //
                if (!userSkill.getUser().getId().equals(user.getId())) {
                    throw new APIException(ErrorEnum.INVALID_REQUEST, "UserSkill ID " + userSkillId + " không thuộc về user " + user.getId()); //
                }
                UserCertificateValidatesUserSkill validationLink = UserCertificateValidatesUserSkill.builder()
                        .userCertificate(savedCert)
                        .userSkill(userSkill)
                        .createdAt(LocalDateTime.now())
                        .createdBy(CommonUtils.getCurrentUserName())
                        .build();
                userCertValidatesSkillRepo.save(validationLink);
            }
        }
        return savedCert.getId();
    }

    @Override
    @Transactional
    public void updateCertificate(Integer id, CertificateDTO.UpdateCertificateRequest dto) {
        CertificateEntity cert = certificateRepo.findById(id)
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Certificate ID không tìm thấy: " + id)); //

        ObjectNode snap = CommonUtils.toCertificateSnapshot(cert); //
        ArrayNode newHistory = CommonUtils.appendHistory(cert.getHistory(), snap); //
        cert.setHistory(newHistory); //

        if (dto.certificateTemplateId() != null) {
            CertificateTemplateEntity template = templateRepo.findById(dto.certificateTemplateId())
                    .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Certificate Template ID không tìm thấy: " + dto.certificateTemplateId()));
            cert.setTemplate(template);
            if (dto.certificateType() == null && template.getDefaultCertificateType() != null) {
                cert.setCertificateType(template.getDefaultCertificateType());
            }
            if (dto.institution() == null && template.getIssuingOrganization() != null) {
                cert.setInstitution(template.getIssuingOrganization());
            }
        } else {
            cert.setTemplate(null);
        }

        if (dto.certificateType() != null) {
            cert.setCertificateType(dto.certificateType());
        }
        cert.setName(dto.name());
        if (dto.institution() != null) {
            cert.setInstitution(dto.institution());
        }
        cert.setIssueDate(dto.issueDate());
        cert.setExpiryDate(dto.expiryDate());
        cert.setUpdatedAt(LocalDateTime.now());
        cert.setUpdatedBy(CommonUtils.getCurrentUserName());

        // Update Tags
        cert.getTags().clear();
        if (dto.tagNames() != null && !dto.tagNames().isEmpty()) {
            Set<CertificateTagEntity> tagsToAssociate = new HashSet<>();
            for (String tagName : dto.tagNames()) {
                CertificateTagEntity tag = tagRepo.findByNameIgnoreCase(tagName)
                        .orElseGet(() -> {
                            CertificateTagEntity newTag = CertificateTagEntity.builder()
                                    .name(tagName)
                                    .createdAt(LocalDateTime.now())
                                    .createdBy(CommonUtils.getCurrentUserName())
                                    .build();
                            return tagRepo.save(newTag);
                        });
                tagsToAssociate.add(tag);
            }
            cert.setTags(tagsToAssociate);
        }

        // Update UserSkill validations
        userCertValidatesSkillRepo.deleteByUserCertificateId(cert.getId());
        // cert.getValidatedUserSkills().clear(); // JPA handles this with orphanRemoval on the collection

        if (dto.validatedUserSkillIds() != null && !dto.validatedUserSkillIds().isEmpty()) {
            for (Integer userSkillId : dto.validatedUserSkillIds()) {
                UserSkillEntity userSkill = userSkillRepo.findById(userSkillId)
                        .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "UserSkill ID không tìm thấy: " + userSkillId));
                if (!userSkill.getUser().getId().equals(cert.getUser().getId())) {
                    throw new APIException(ErrorEnum.INVALID_REQUEST, "UserSkill ID " + userSkillId + " không thuộc về user của chứng chỉ.");
                }
                UserCertificateValidatesUserSkill validationLink = UserCertificateValidatesUserSkill.builder()
                        .userCertificate(cert)
                        .userSkill(userSkill)
                        .createdAt(LocalDateTime.now())
                        .createdBy(CommonUtils.getCurrentUserName())
                        .build();
                userCertValidatesSkillRepo.save(validationLink);
            }
        }
        certificateRepo.save(cert);
    }

    @Override
    @Transactional
    public CertificateDTO.CertificateDetail getCertificateDetail(Integer id) {
        CertificateEntity cert = certificateRepo.findById(id)
                .filter(c -> !Boolean.TRUE.equals(c.getIsDeleted()))
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Certificate ID không tìm thấy hoặc đã bị xóa: " + id));

        UserEntity user = cert.getUser();
        CertificateTemplateEntity template = cert.getTemplate();

        Set<CertificateTagDTO.TagListItem> tagItems = cert.getTags().stream()
                .map(tag -> CertificateTagDTO.TagListItem.builder().id(tag.getId()).name(tag.getName()).description(tag.getDescription()).build())
                .collect(Collectors.toSet());

        List<UserCertificateValidatesUserSkill> validationLinks = userCertValidatesSkillRepo.findByUserCertificate_Id(cert.getId());
        Set<UserSkillDTO.USListItem> validatedUserSkillItems = validationLinks.stream()
                .map(link -> {
                    UserSkillEntity us = link.getUserSkill();
                    SkillEntity skill = us.getSkill();
                    return UserSkillDTO.USListItem.builder()
                            .id(us.getId())
                            .skillId(skill.getId())
                            .skillName(skill.getName())
                            .isVerified(us.getIsVerified())
                            .description(us.getDescription())
                            .build();
                })
                .collect(Collectors.toSet());

        return CertificateDTO.CertificateDetail.builder()
                .id(cert.getId())
                .userId(user.getId())
                .userName(user.getUsername()) // Consider using a full name if available
                .certificateTemplateId(template != null ? template.getId() : null)
                .certificateTemplateName(template != null ? template.getName() : null)
                .certificateType(cert.getCertificateType())
                .name(cert.getName())
                .institution(cert.getInstitution())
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
                .build();
    }

    @Override
    @Transactional
    public void deleteCertificate(Integer id) {
        CertificateEntity cert = certificateRepo.findById(id)
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Certificate ID không tìm thấy: " + id)); //

        ObjectNode snap = CommonUtils.toCertificateSnapshot(cert); //
        ArrayNode newHistory = CommonUtils.appendHistory(cert.getHistory(), snap); //
        cert.setHistory(newHistory); //

        cert.setIsDeleted(true); //
        cert.setUpdatedAt(LocalDateTime.now()); //
        cert.setUpdatedBy(CommonUtils.getCurrentUserName()); //
        certificateRepo.save(cert); //
    }

    @Override
    @Transactional
    public PaginatedResponse<CertificateDTO.CertificateListItem> listCertificatesByUserSkill(
            Integer userSkillId, String sortBy, String sortDir, int page, int size) {

        userSkillRepo.findById(userSkillId)
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "UserSkill ID không tìm thấy: " + userSkillId)); //

        String effectiveSortBy = "userCertificate.issueDate"; // Default sort for this specific query context
        if ("name".equalsIgnoreCase(sortBy)) {
            effectiveSortBy = "userCertificate.name";
        } else if ("type".equalsIgnoreCase(sortBy)) {
            effectiveSortBy = "userCertificate.certificateType";
        } // Add more specific field mappings if needed

        Sort sort = Sort.by(effectiveSortBy); //
        sort = "desc".equalsIgnoreCase(sortDir) ? sort.descending() : sort.ascending(); //
        Pageable pageable = PageRequest.of(page, size, sort); //

        Page<CertificateEntity> pageData = certificateRepo.findByUserSkillIdViaValidationLink(userSkillId, pageable); //

        List<CertificateDTO.CertificateListItem> items = pageData.getContent().stream()
                .map(c -> {
                    String templateName = c.getTemplate() != null ? c.getTemplate().getName() : null;
                    return CertificateDTO.CertificateListItem.builder()
                            .id(c.getId())
                            .name(c.getName())
                            .certificateTemplateName(templateName)
                            .certificateType(c.getCertificateType())
                            .institution(c.getInstitution())
                            .issueDate(c.getIssueDate())
                            .expiryDate(c.getExpiryDate())
                            .isDeleted(c.getIsDeleted())
                            .build();
                })
                .collect(Collectors.toList()); //

        return PaginatedResponse.<CertificateDTO.CertificateListItem>builder() //
                .data(items)
                .currentPage(pageData.getNumber()) //
                .pageSize(pageData.getSize()) //
                .totalItems(pageData.getTotalElements()) //
                .totalPages(pageData.getTotalPages()) //
                .build();
    }

    @Override
    @Transactional
    public PaginatedResponse<CertificateDTO.CertificateListItem> listCertificatesByUser(
            Integer userId, String sortBy, String sortDir, int page, int size) {

        userRepo.findById(userId)
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "User ID không tìm thấy: " + userId)); //

        Sort sort = Sort.by(sortBy == null || sortBy.isBlank() ? "issueDate" : sortBy); //
        sort = "desc".equalsIgnoreCase(sortDir) ? sort.descending() : sort.ascending(); //
        Pageable pageable = PageRequest.of(page, size, sort); //

        Page<CertificateEntity> pageData = certificateRepo.findByUser_IdAndIsDeletedFalse(userId, pageable); //

        List<CertificateDTO.CertificateListItem> items = pageData.getContent().stream()
                .map(c -> {
                    String templateName = c.getTemplate() != null ? c.getTemplate().getName() : null;
                    return CertificateDTO.CertificateListItem.builder()
                            .id(c.getId())
                            .name(c.getName())
                            .certificateTemplateName(templateName)
                            .certificateType(c.getCertificateType())
                            .institution(c.getInstitution())
                            .issueDate(c.getIssueDate())
                            .expiryDate(c.getExpiryDate())
                            .isDeleted(c.getIsDeleted())
                            .build();
                })
                .collect(Collectors.toList()); //

        return PaginatedResponse.<CertificateDTO.CertificateListItem>builder() //
                .data(items)
                .currentPage(pageData.getNumber()) //
                .pageSize(pageData.getSize()) //
                .totalItems(pageData.getTotalElements()) //
                .totalPages(pageData.getTotalPages()) //
                .build();
    }
}