package com.chp.chpers.service.impl;

import com.chp.chpers.common.constant.ErrorEnum;
import com.chp.chpers.common.exception.APIException;
import com.chp.chpers.dto.CertificateStandardDTO;
import com.chp.chpers.dto.SkillDTO;
import com.chp.chpers.entity.CertificateStandardEntity;
import com.chp.chpers.entity.SkillEntity;
import com.chp.chpers.model.PaginatedResponse;
import com.chp.chpers.repository.CertificateStandardRepository;
import com.chp.chpers.repository.SkillRepository;
import com.chp.chpers.service.CertificateStandardService;
import com.chp.chpers.util.CommonUtils;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CertificateStandardServiceImpl implements CertificateStandardService {

    private final CertificateStandardRepository standardRepository;
    private final SkillRepository skillRepository;

    @Override
    @Transactional
    public CertificateStandardDTO.StandardDetail createStandard(CertificateStandardDTO.CreateStandardRequest request) {
        // Bước 1: Tìm kiếm theo tên, không quan tâm isDeleted
        Optional<CertificateStandardEntity> existingOpt = standardRepository.findByNameIgnoreCase(request.name());

        if (existingOpt.isPresent()) {
            CertificateStandardEntity existingStandard = existingOpt.get();
            // Bước 2: Nếu tìm thấy...
            if (Boolean.TRUE.equals(existingStandard.getIsDeleted())) {
                existingStandard.setIsDeleted(false);
                existingStandard.setDescription(request.description());
                existingStandard.setIssuingOrganization(request.issuingOrganization());
                existingStandard.setType(request.type());
                existingStandard.setUpdatedAt(LocalDateTime.now());
                existingStandard.setUpdatedBy(CommonUtils.getCurrentUserName());

                // Xóa các skill cũ và cập nhật skill mới (nếu có)
                existingStandard.getValidatedSkills().clear();
                if (!CollectionUtils.isEmpty(request.validatedSkillIds())) {
                    List<SkillEntity> skills = skillRepository.findByIdInAndIsDeletedFalse(request.validatedSkillIds());
                    if (skills.size() != request.validatedSkillIds().size()) {
                        throw new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Một hoặc nhiều Skill ID không tồn tại hoặc đã bị xóa.");
                    }
                    existingStandard.setValidatedSkills(new HashSet<>(skills));
                }

                CertificateStandardEntity restoredStandard = standardRepository.save(existingStandard);
                return mapToDetailDTO(restoredStandard);
            } else {
                // ...và nó đang hoạt động -> Báo lỗi trùng lặp
                throw new APIException(ErrorEnum.DUPLICATE_ENTRY, "Chuẩn chứng chỉ với tên '" + request.name() + "' đã tồn tại.");
            }
        }

        // Bước 3: Nếu không tìm thấy, tạo mới hoàn toàn
        CertificateStandardEntity standard = CertificateStandardEntity.builder()
                .name(request.name())
                .description(request.description())
                .issuingOrganization(request.issuingOrganization())
                .type(request.type())
                .createdAt(LocalDateTime.now())
                .createdBy(CommonUtils.getCurrentUserName())
                .updatedAt(LocalDateTime.now())
                .updatedBy(CommonUtils.getCurrentUserName())
                .isDeleted(false)
                .version(1)
                .validatedSkills(new HashSet<>())
                .build();

        if (!CollectionUtils.isEmpty(request.validatedSkillIds())) {
            List<SkillEntity> skills = skillRepository.findByIdInAndIsDeletedFalse(request.validatedSkillIds());
            if (skills.size() != request.validatedSkillIds().size()) {
                throw new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Một hoặc nhiều Skill ID không tồn tại hoặc đã bị xóa.");
            }
            standard.setValidatedSkills(new HashSet<>(skills));
        }

        CertificateStandardEntity savedStandard = standardRepository.save(standard);
        return mapToDetailDTO(savedStandard);
    }

    @Override
    @Transactional
    public CertificateStandardDTO.StandardDetail updateStandard(Integer standardId, CertificateStandardDTO.UpdateStandardRequest request) {
        CertificateStandardEntity standard = standardRepository.findByIdAndIsDeletedFalse(standardId)
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Chuẩn chứng chỉ ID không tìm thấy: " + standardId));

        standardRepository.findByNameIgnoreCaseAndIsDeletedFalse(request.name()).ifPresent(existingStandard -> {
            if (!existingStandard.getId().equals(standardId)) {
                throw new APIException(ErrorEnum.DUPLICATE_ENTRY, "Chuẩn chứng chỉ với tên '" + request.name() + "' đã tồn tại.");
            }
        });

        standard.setName(request.name());
        standard.setDescription(request.description());
        standard.setIssuingOrganization(request.issuingOrganization());
        standard.setType(request.type());
        standard.setUpdatedAt(LocalDateTime.now());
        standard.setUpdatedBy(CommonUtils.getCurrentUserName());

        standard.getValidatedSkills().clear();
        if (!CollectionUtils.isEmpty(request.validatedSkillIds())) {
            List<SkillEntity> skills = skillRepository.findByIdInAndIsDeletedFalse(request.validatedSkillIds());
            if (skills.size() != request.validatedSkillIds().size()) {
                throw new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Một hoặc nhiều Skill ID không tồn tại hoặc đã bị xóa.");
            }
            standard.setValidatedSkills(new HashSet<>(skills));
        }

        CertificateStandardEntity updatedStandard = standardRepository.save(standard);
        return mapToDetailDTO(updatedStandard);
    }

    @Override
    @Transactional
    public void deleteStandard(Integer standardId) {
        CertificateStandardEntity standard = standardRepository.findByIdAndIsDeletedFalse(standardId)
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Chuẩn chứng chỉ ID không tìm thấy: " + standardId));

        standard.setIsDeleted(true);
        standard.setUpdatedAt(LocalDateTime.now());
        standard.setUpdatedBy(CommonUtils.getCurrentUserName());
        standardRepository.save(standard);
    }

    @Override
    public CertificateStandardDTO.StandardDetail getStandardDetail(Integer standardId) {
        CertificateStandardEntity standard = standardRepository.findByIdWithSkillsAndIsDeletedFalse(standardId)
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Chuẩn chứng chỉ ID không tìm thấy: " + standardId));
        return mapToDetailDTO(standard);
    }

    @Override
    public List<CertificateStandardDTO.StandardListItem> getAllStandards() {
        return standardRepository.findByIsDeletedFalse().stream()
                .map(this::mapToListDTO)
                .collect(Collectors.toList());
    }

    @Override
    public PaginatedResponse<CertificateStandardDTO.StandardListItem> listStandards(String searchTerm, int page, int size, String sortBy, String sortDir) {
        Sort sort = Sort.by(sortBy == null || sortBy.isBlank() ? "name" : sortBy);
        sort = "desc".equalsIgnoreCase(sortDir) ? sort.descending() : sort.ascending();
        Pageable pageable = PageRequest.of(page, size, sort);

        Page<CertificateStandardEntity> pageData;
        if (StringUtils.hasText(searchTerm)) {
            pageData = standardRepository.searchAndIsDeletedFalse(searchTerm, pageable);
        } else {
            pageData = standardRepository.findByIsDeletedFalse(pageable);
        }

        List<CertificateStandardDTO.StandardListItem> listItems = pageData.getContent().stream()
                .map(this::mapToListDTO)
                .collect(Collectors.toList());

        return PaginatedResponse.<CertificateStandardDTO.StandardListItem>builder()
                .data(listItems)
                .currentPage(pageData.getNumber())
                .pageSize(pageData.getSize())
                .totalItems(pageData.getTotalElements())
                .totalPages(pageData.getTotalPages())
                .build();
    }

    @Override
    @Transactional
    public void addSkillsToStandard(Integer standardId, Set<Integer> skillIds) {
        CertificateStandardEntity standard = standardRepository.findByIdWithSkillsAndIsDeletedFalse(standardId)
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Chuẩn chứng chỉ ID không tìm thấy: " + standardId));

        List<SkillEntity> skillsToAdd = skillRepository.findByIdInAndIsDeletedFalse(skillIds);
        if (skillsToAdd.size() != skillIds.size()) {
            throw new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Một hoặc nhiều Skill ID không tồn tại hoặc đã bị xóa.");
        }
        standard.getValidatedSkills().addAll(skillsToAdd);
        standardRepository.save(standard);
    }

    @Override
    @Transactional
    public void removeSkillFromStandard(Integer standardId, Integer skillId) {
        CertificateStandardEntity standard = standardRepository.findByIdWithSkillsAndIsDeletedFalse(standardId)
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Chuẩn chứng chỉ ID không tìm thấy: " + standardId));

        SkillEntity skillToRemove = skillRepository.findById(skillId)
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Skill ID không tìm thấy: " + skillId));

        standard.getValidatedSkills().remove(skillToRemove);
        standardRepository.save(standard);
    }

    @Override
    @Transactional
    public void setSkillsForStandard(Integer standardId, Set<Integer> skillIds) {
        CertificateStandardEntity standard = standardRepository.findByIdWithSkillsAndIsDeletedFalse(standardId)
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Chuẩn chứng chỉ ID không tìm thấy: " + standardId));

        standard.getValidatedSkills().clear();
        if (!CollectionUtils.isEmpty(skillIds)) {
            List<SkillEntity> skillsToSet = skillRepository.findByIdInAndIsDeletedFalse(skillIds);
            if (skillsToSet.size() != skillIds.size()) {
                throw new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Một hoặc nhiều Skill ID không tồn tại hoặc đã bị xóa.");
            }
            standard.setValidatedSkills(new HashSet<>(skillsToSet));
        }
        standardRepository.save(standard);
    }

    private CertificateStandardDTO.StandardDetail mapToDetailDTO(CertificateStandardEntity standard) {
        Set<SkillDTO.SkillListItem> skillListItems = standard.getValidatedSkills().stream()
                .map(skill -> SkillDTO.SkillListItem.builder()
                        .id(skill.getId())
                        .name(skill.getName())
                        .description(skill.getDescription())
                        .build())
                .collect(Collectors.toSet());

        return CertificateStandardDTO.StandardDetail.builder()
                .id(standard.getId())
                .name(standard.getName())
                .description(standard.getDescription())
                .issuingOrganization(standard.getIssuingOrganization())
                .type(standard.getType())
                .validatedSkills(skillListItems)
                .createdAt(standard.getCreatedAt())
                .createdBy(standard.getCreatedBy())
                .updatedAt(standard.getUpdatedAt())
                .updatedBy(standard.getUpdatedBy())
                .version(standard.getVersion())
                .isDeleted(standard.getIsDeleted())
                .build();
    }

    private CertificateStandardDTO.StandardListItem mapToListDTO(CertificateStandardEntity standard) {
        return CertificateStandardDTO.StandardListItem.builder()
                .id(standard.getId())
                .name(standard.getName())
                .issuingOrganization(standard.getIssuingOrganization())
                .type(standard.getType())
                .isDeleted(standard.getIsDeleted())
                .build();
    }
}