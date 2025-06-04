package com.chp.chpers.service.impl;

import com.chp.chpers.common.constant.ErrorEnum;
import com.chp.chpers.common.exception.APIException;
import com.chp.chpers.dto.CertificateTemplateDTO;
import com.chp.chpers.dto.SkillDTO;
import com.chp.chpers.entity.CertificateTemplateEntity;
import com.chp.chpers.entity.SkillEntity;
import com.chp.chpers.model.PaginatedResponse;
import com.chp.chpers.repository.CertificateTemplateRepository;
import com.chp.chpers.repository.SkillRepository;
import com.chp.chpers.service.CertificateTemplateService;
import com.chp.chpers.util.CommonUtils;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;


import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CertificateTemplateServiceImpl implements CertificateTemplateService {

    private final CertificateTemplateRepository templateRepository;
    private final SkillRepository skillRepository;

    @Override
    @Transactional
    public CertificateTemplateDTO.TemplateDetail createTemplate(CertificateTemplateDTO.CreateTemplateRequest request) {
        templateRepository.findByNameIgnoreCaseAndIsDeletedFalse(request.name()).ifPresent(t -> {
            throw new APIException(ErrorEnum.DUPLICATE_ENTRY, "Mẫu chứng chỉ với tên '" + request.name() + "' đã tồn tại.");
        });

        CertificateTemplateEntity template = CertificateTemplateEntity.builder()
                .name(request.name())
                .description(request.description())
                .issuingOrganization(request.issuingOrganization())
                .defaultCertificateType(request.defaultCertificateType())
                .defaultValidityMonths(request.defaultValidityMonths())
                .createdAt(LocalDateTime.now())
                .createdBy(CommonUtils.getCurrentUserName())
                .updatedAt(LocalDateTime.now())
                .updatedBy(CommonUtils.getCurrentUserName())
                .isDeleted(false)
                .version(1)
                .providedSkills(new HashSet<>())
                .build();

        if (!CollectionUtils.isEmpty(request.providedSkillIds())) {
            List<SkillEntity> skills = skillRepository.findByIdInAndIsDeletedFalse(request.providedSkillIds());
            if (skills.size() != request.providedSkillIds().size()) {
                throw new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Một hoặc nhiều Skill ID không tồn tại hoặc đã bị xóa.");
            }
            template.setProvidedSkills(new HashSet<>(skills));
        }

        CertificateTemplateEntity savedTemplate = templateRepository.save(template);
        return mapToDetailDTO(savedTemplate);
    }

    @Override
    @Transactional
    public CertificateTemplateDTO.TemplateDetail updateTemplate(Integer templateId, CertificateTemplateDTO.UpdateTemplateRequest request) {
        CertificateTemplateEntity template = templateRepository.findByIdAndIsDeletedFalse(templateId)
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Mẫu chứng chỉ ID không tìm thấy: " + templateId));

        if (!template.getName().equalsIgnoreCase(request.name())) {
            templateRepository.findByNameIgnoreCaseAndIsDeletedFalse(request.name()).ifPresent(t -> {
                if(!t.getId().equals(templateId)) {
                    throw new APIException(ErrorEnum.DUPLICATE_ENTRY, "Mẫu chứng chỉ với tên '" + request.name() + "' đã tồn tại.");
                }
            });
        }

        template.setName(request.name());
        template.setDescription(request.description());
        template.setIssuingOrganization(request.issuingOrganization());
        template.setDefaultCertificateType(request.defaultCertificateType());
        template.setDefaultValidityMonths(request.defaultValidityMonths());
        template.setUpdatedAt(LocalDateTime.now());
        template.setUpdatedBy(CommonUtils.getCurrentUserName());

        // Update skills
        template.getProvidedSkills().clear(); // Clear existing skills first
        if (!CollectionUtils.isEmpty(request.providedSkillIds())) {
            List<SkillEntity> skills = skillRepository.findByIdInAndIsDeletedFalse(request.providedSkillIds());
            if (skills.size() != request.providedSkillIds().size()) {
                throw new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Một hoặc nhiều Skill ID không tồn tại hoặc đã bị xóa khi cập nhật template.");
            }
            template.setProvidedSkills(new HashSet<>(skills));
        }

        CertificateTemplateEntity updatedTemplate = templateRepository.save(template);
        return mapToDetailDTO(updatedTemplate);
    }

    @Override
    @Transactional
    public void deleteTemplate(Integer templateId) {
        CertificateTemplateEntity template = templateRepository.findByIdAndIsDeletedFalse(templateId)
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Mẫu chứng chỉ ID không tìm thấy: " + templateId));

        // Consider if templates in use by CertificateEntity instances should prevent deletion.
        // For now, soft delete.
        template.setIsDeleted(true);
        template.setUpdatedAt(LocalDateTime.now());
        template.setUpdatedBy(CommonUtils.getCurrentUserName());
        templateRepository.save(template);
    }

    @Override
    public CertificateTemplateDTO.TemplateDetail getTemplateDetail(Integer templateId) {
        // Use query with fetch to get skills in one go
        CertificateTemplateEntity template = templateRepository.findByIdWithSkillsAndIsDeletedFalse(templateId)
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Mẫu chứng chỉ ID không tìm thấy: " + templateId));
        return mapToDetailDTO(template);
    }

    @Override
    public List<CertificateTemplateDTO.TemplateListItem> getAllTemplates() {
        return templateRepository.findByIsDeletedFalse().stream()
                .map(this::mapToListDTO)
                .collect(Collectors.toList());
    }

    @Override
    public PaginatedResponse<CertificateTemplateDTO.TemplateListItem> listTemplates(String searchTerm, int page, int size, String sortBy, String sortDir) {
        Sort sort = Sort.by(sortBy == null || sortBy.isBlank() ? "name" : sortBy);
        sort = "desc".equalsIgnoreCase(sortDir) ? sort.descending() : sort.ascending();
        Pageable pageable = PageRequest.of(page, size, sort);

        Page<CertificateTemplateEntity> pageData;
        if (StringUtils.hasText(searchTerm)) {
            pageData = templateRepository.searchAndIsDeletedFalse(searchTerm, pageable);
        } else {
            pageData = templateRepository.findByIsDeletedFalse(pageable);
        }

        List<CertificateTemplateDTO.TemplateListItem> listItems = pageData.getContent().stream()
                .map(this::mapToListDTO)
                .collect(Collectors.toList());

        return PaginatedResponse.<CertificateTemplateDTO.TemplateListItem>builder()
                .data(listItems)
                .currentPage(pageData.getNumber())
                .pageSize(pageData.getSize())
                .totalItems(pageData.getTotalElements())
                .totalPages(pageData.getTotalPages())
                .build();
    }

    @Override
    @Transactional
    public void addSkillsToTemplate(Integer templateId, Set<Integer> skillIds) {
        CertificateTemplateEntity template = templateRepository.findByIdWithSkillsAndIsDeletedFalse(templateId)
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Mẫu chứng chỉ ID không tìm thấy: " + templateId));

        List<SkillEntity> skillsToAdd = skillRepository.findByIdInAndIsDeletedFalse(skillIds);
        if (skillsToAdd.size() != skillIds.size()) {
            throw new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Một hoặc nhiều Skill ID không tồn tại hoặc đã bị xóa khi thêm vào template.");
        }
        template.getProvidedSkills().addAll(skillsToAdd);
        templateRepository.save(template);
    }

    @Override
    @Transactional
    public void removeSkillFromTemplate(Integer templateId, Integer skillId) {
        CertificateTemplateEntity template = templateRepository.findByIdWithSkillsAndIsDeletedFalse(templateId)
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Mẫu chứng chỉ ID không tìm thấy: " + templateId));

        SkillEntity skillToRemove = skillRepository.findById(skillId)
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Skill ID không tìm thấy: " + skillId));

        template.getProvidedSkills().remove(skillToRemove);
        templateRepository.save(template);
    }

    @Override
    @Transactional
    public void setSkillsForTemplate(Integer templateId, Set<Integer> skillIds) {
        CertificateTemplateEntity template = templateRepository.findByIdWithSkillsAndIsDeletedFalse(templateId)
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Mẫu chứng chỉ ID không tìm thấy: " + templateId));

        template.getProvidedSkills().clear();
        if (!CollectionUtils.isEmpty(skillIds)) {
            List<SkillEntity> skillsToSet = skillRepository.findByIdInAndIsDeletedFalse(skillIds);
            if (skillsToSet.size() != skillIds.size()) {
                throw new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Một hoặc nhiều Skill ID không tồn tại hoặc đã bị xóa khi thiết lập cho template.");
            }
            template.setProvidedSkills(new HashSet<>(skillsToSet));
        }
        templateRepository.save(template);
    }


    private CertificateTemplateDTO.TemplateDetail mapToDetailDTO(CertificateTemplateEntity template) {
        Set<SkillDTO.SkillListItem> skillListItems = template.getProvidedSkills().stream()
                .map(skill -> SkillDTO.SkillListItem.builder()
                        .id(skill.getId())
                        .name(skill.getName())
                        .description(skill.getDescription())
                        .build())
                .collect(Collectors.toSet());

        return CertificateTemplateDTO.TemplateDetail.builder()
                .id(template.getId())
                .name(template.getName())
                .description(template.getDescription())
                .issuingOrganization(template.getIssuingOrganization())
                .defaultCertificateType(template.getDefaultCertificateType())
                .defaultValidityMonths(template.getDefaultValidityMonths())
                .providedSkills(skillListItems)
                .createdAt(template.getCreatedAt())
                .createdBy(template.getCreatedBy())
                .updatedAt(template.getUpdatedAt())
                .updatedBy(template.getUpdatedBy())
                .version(template.getVersion())
                .isDeleted(template.getIsDeleted())
                .build();
    }

    private CertificateTemplateDTO.TemplateListItem mapToListDTO(CertificateTemplateEntity template) {
        return CertificateTemplateDTO.TemplateListItem.builder()
                .id(template.getId())
                .name(template.getName())
                .issuingOrganization(template.getIssuingOrganization())
                .defaultCertificateType(template.getDefaultCertificateType())
                .isDeleted(template.getIsDeleted())
                .build();
    }
}