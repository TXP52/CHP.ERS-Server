// File: src/main/java/com/chp/chpers/service/impl/SkillServiceImpl.java
package com.chp.chpers.service.impl;

import com.chp.chpers.common.constant.ErrorEnum;
import com.chp.chpers.common.exception.APIException;
import com.chp.chpers.dto.SkillDTO;
import com.chp.chpers.entity.SkillEntity;
import com.chp.chpers.model.PaginatedResponse;
import com.chp.chpers.repository.CertificateStandardRepository; // Import mới
import com.chp.chpers.repository.SkillRepository;
import com.chp.chpers.repository.UserSkillRepository;         // Import mới
import com.chp.chpers.service.SkillService;
import com.chp.chpers.util.CommonUtils;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class SkillServiceImpl implements SkillService {

    private final SkillRepository skillRepo;
    private final UserSkillRepository userSkillRepo;
    private final CertificateStandardRepository standardRepo;

    @Override
    @Transactional
    public Integer createSkill(SkillDTO.CreateSkillRequest dto) {
        skillRepo.findByNameIgnoreCaseAndIsDeletedFalse(dto.name()).ifPresent(existingSkill -> {
            throw new APIException(
                    ErrorEnum.SKILL_EXIST,
                    "Kỹ năng '" + dto.name() + "' đã tồn tại"
            );
        });

        SkillEntity skill = SkillEntity.builder()
                .name(dto.name())
                .description(dto.description())
                .createdAt(LocalDateTime.now())
                .createdBy(CommonUtils.getCurrentUserName())
                .updatedAt(LocalDateTime.now())
                .updatedBy(CommonUtils.getCurrentUserName())
                .version(1)
                .isDeleted(false)
                .history(CommonUtils.MAPPER.createArrayNode())
                .build();

        skillRepo.save(skill);
        return skill.getId();
    }

    @Override
    @Transactional
    public void updateSkill(Integer id, SkillDTO.UpdateSkillRequest dto) {
        SkillEntity skill = skillRepo.findById(id)
                .orElseThrow(() -> new APIException(
                        ErrorEnum.SKILL_NOT_FOUND,
                        "Không tìm thấy kỹ năng ID " + id
                ));

        if (!skill.getName().equalsIgnoreCase(dto.name())) {
            skillRepo.findByNameIgnoreCaseAndIsDeletedFalse(dto.name()).ifPresent(existing -> {
                if (!existing.getId().equals(id)) {
                    throw new APIException(
                            ErrorEnum.SKILL_EXIST,
                            "Kỹ năng '" + dto.name() + "' đã tồn tại"
                    );
                }
            });
        }

        ObjectNode snap = CommonUtils.toSkillSnapshot(skill);
        ArrayNode newHistory = CommonUtils.appendHistory(skill.getHistory(), snap);
        skill.setHistory(newHistory);

        skill.setName(dto.name());
        skill.setDescription(dto.description());
        skill.setUpdatedAt(LocalDateTime.now());
        skill.setUpdatedBy(CommonUtils.getCurrentUserName());
        skillRepo.save(skill);
    }

    @Override
    @Transactional
    public void deleteSkill(Integer id) {
        SkillEntity skill = skillRepo.findById(id)
                .orElseThrow(() -> new APIException(
                        ErrorEnum.RESOURCE_NOT_FOUND,
                        "Không tìm thấy kỹ năng ID " + id
                ));

        boolean isUsedByUser = userSkillRepo.existsBySkill_IdAndIsDeletedFalse(id);
        if (isUsedByUser) {
            throw new APIException(ErrorEnum.OPERATION_NOT_ALLOWED, "Không thể xóa. Kỹ năng đang được nhân viên sử dụng.");
        }

        boolean isUsedByStandard = standardRepo.existsByValidatedSkills_IdAndIsDeletedFalse(id);
        if (isUsedByStandard) {
            throw new APIException(ErrorEnum.OPERATION_NOT_ALLOWED, "Không thể xóa. Kỹ năng đang được liên kết với một Chuẩn chứng chỉ.");
        }

        skill.setIsDeleted(true);
        skill.setUpdatedAt(LocalDateTime.now());
        skill.setUpdatedBy(CommonUtils.getCurrentUserName());
        skillRepo.save(skill);
    }

    @Override
    public SkillDTO.SkillDetail getSkillDetail(Integer id) {
        SkillEntity skill = skillRepo.findById(id)
                .orElseThrow(() -> new APIException(
                        ErrorEnum.RESOURCE_NOT_FOUND,
                        "Không tìm thấy kỹ năng ID " + id
                ));
        return SkillDTO.SkillDetail.builder()
                .id(skill.getId())
                .name(skill.getName())
                .description(skill.getDescription())
                .createdAt(skill.getCreatedAt())
                .createdBy(skill.getCreatedBy())
                .updatedAt(skill.getUpdatedAt())
                .updatedBy(skill.getUpdatedBy())
                .build();
    }

    @Override
    public PaginatedResponse<SkillDTO.SkillListItem> listSkills(
            String search, String sortBy, String sortDir, int page, int size) {

        Sort sort = Sort.by(sortBy == null || sortBy.isBlank() ? "name" : sortBy);
        sort = "asc".equalsIgnoreCase(sortDir) ? sort.ascending() : sort.descending();

        Pageable pageable = PageRequest.of(page, size, sort);

        Page<SkillEntity> pageData = skillRepo.findByIsDeletedFalseAndNameContainingIgnoreCase(
                search == null ? "" : search, pageable);

        List<SkillDTO.SkillListItem> items = pageData.getContent().stream()
                .map(s -> SkillDTO.SkillListItem.builder()
                        .id(s.getId())
                        .name(s.getName())
                        .description(s.getDescription())
                        .build())
                .collect(Collectors.toList());

        return PaginatedResponse.<SkillDTO.SkillListItem>builder()
                .data(items)
                .currentPage(pageData.getNumber())
                .pageSize(pageData.getSize())
                .totalItems(pageData.getTotalElements())
                .totalPages(pageData.getTotalPages())
                .build();
    }
}