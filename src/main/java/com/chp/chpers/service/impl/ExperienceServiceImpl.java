package com.chp.chpers.service.impl;

import com.chp.chpers.common.constant.ErrorEnum;
import com.chp.chpers.common.exception.APIException;
import com.chp.chpers.dto.ExperienceDTO;
import com.chp.chpers.entity.ExperienceEntity;
import com.chp.chpers.entity.UserSkillEntity;
import com.chp.chpers.model.PaginatedResponse;
import com.chp.chpers.repository.ExperienceRepository;
import com.chp.chpers.repository.UserSkillRepository;
import com.chp.chpers.service.ExperienceService;
import com.chp.chpers.util.CommonUtils;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ExperienceServiceImpl implements ExperienceService {

    private final ExperienceRepository experienceRepo;
    private final UserSkillRepository userSkillRepo;

    @Override
    @Transactional
    public Integer createExperience(ExperienceDTO.CreateRequest dto) {
        UserSkillEntity us = null;
        if (dto.userSkillId() != null) {
            us = userSkillRepo.findById(dto.userSkillId())
                    .orElseThrow(() -> new APIException(
                            ErrorEnum.RESOURCE_NOT_FOUND,
                            "Không tìm thấy UserSkill ID " + dto.userSkillId()
                    ));
        }

        ExperienceEntity exp = ExperienceEntity.builder()
                .userSkill(us)
                .companyName(dto.companyName())
                .roleTitle(dto.roleTitle())
                .contactPerson(dto.contactPerson())
                .contactEmail(dto.contactEmail())
                .contactPhone(dto.contactPhone())
                .startDate(dto.startDate())
                .endDate(dto.endDate())
                .description(dto.description())
                .createdAt(LocalDateTime.now())
                .createdBy(CommonUtils.getCurrentUserName())
                .updatedAt(LocalDateTime.now())
                .updatedBy(CommonUtils.getCurrentUserName())
                .isDeleted(false)
                .version(1)
                .history(CommonUtils.MAPPER.createArrayNode())
                .build();

        experienceRepo.save(exp);
        return exp.getId();
    }

    @Override
    @Transactional
    public void updateExperience(Integer id, ExperienceDTO.UpdateRequest dto) {
        ExperienceEntity exp = experienceRepo.findById(id)
                .orElseThrow(() -> new APIException(
                        ErrorEnum.RESOURCE_NOT_FOUND,
                        "Không tìm thấy Experience ID " + id
                ));

        // 1. Snapshot cũ
        ObjectNode snap = CommonUtils.MAPPER.createObjectNode();
        snap.put("companyName", exp.getCompanyName());
        snap.put("roleTitle", exp.getRoleTitle());
        snap.put("contactPerson", exp.getContactPerson());
        snap.put("contactEmail", exp.getContactEmail());
        snap.put("contactPhone", exp.getContactPhone());
        snap.put("startDate", exp.getStartDate() != null ? exp.getStartDate().toString() : null);
        snap.put("endDate", exp.getEndDate() != null ? exp.getEndDate().toString() : null);
        snap.put("description", exp.getDescription());
        snap.put("updatedAt", exp.getUpdatedAt() != null ? exp.getUpdatedAt().toString() : null);
        snap.put("updatedBy", exp.getUpdatedBy());
        snap.put("version", exp.getVersion());
        ArrayNode newHistory = CommonUtils.appendHistory(exp.getHistory(), snap);
        exp.setHistory(newHistory);

        // 2. Cập nhật
        if (dto.userSkillId() != null) {
            UserSkillEntity us = userSkillRepo.findById(dto.userSkillId())
                    .orElseThrow(() -> new APIException(
                            ErrorEnum.RESOURCE_NOT_FOUND,
                            "Không tìm thấy UserSkill ID " + dto.userSkillId()
                    ));
            exp.setUserSkill(us);
        } else {
            exp.setUserSkill(null);
        }

        exp.setCompanyName(dto.companyName());
        exp.setRoleTitle(dto.roleTitle());
        exp.setContactPerson(dto.contactPerson());
        exp.setContactEmail(dto.contactEmail());
        exp.setContactPhone(dto.contactPhone());
        exp.setStartDate(dto.startDate());
        exp.setEndDate(dto.endDate());
        exp.setDescription(dto.description());
        exp.setUpdatedAt(LocalDateTime.now());
        exp.setUpdatedBy(CommonUtils.getCurrentUserName());

        experienceRepo.save(exp);
    }

    @Override
    @Transactional
    public void deleteExperience(Integer id) {
        ExperienceEntity exp = experienceRepo.findById(id)
                .orElseThrow(() -> new APIException(
                        ErrorEnum.RESOURCE_NOT_FOUND,
                        "Không tìm thấy Experience ID " + id
                ));
        exp.setIsDeleted(true);
        exp.setUpdatedAt(LocalDateTime.now());
        exp.setUpdatedBy(CommonUtils.getCurrentUserName());
        experienceRepo.save(exp);
    }

    @Override
    public ExperienceDTO.Detail getExperienceDetail(Integer id) {
        ExperienceEntity exp = experienceRepo.findById(id)
                .orElseThrow(() -> new APIException(
                        ErrorEnum.RESOURCE_NOT_FOUND,
                        "Không tìm thấy Experience ID " + id
                ));

        Integer userId = null, skillId = null;
        if (exp.getUserSkill() != null) {
            userId = exp.getUserSkill().getUser().getId();
            skillId = exp.getUserSkill().getSkill().getId();
        }

        return ExperienceDTO.Detail.builder()
                .id(exp.getId())
                .userSkillId(exp.getUserSkill() != null ? exp.getUserSkill().getId() : null)
                .userId(userId)
                .skillId(skillId)
                .companyName(exp.getCompanyName())
                .roleTitle(exp.getRoleTitle())
                .contactPerson(exp.getContactPerson())
                .contactEmail(exp.getContactEmail())
                .contactPhone(exp.getContactPhone())
                .startDate(exp.getStartDate())
                .endDate(exp.getEndDate())
                .description(exp.getDescription())
                .createdAt(exp.getCreatedAt())
                .createdBy(exp.getCreatedBy())
                .updatedAt(exp.getUpdatedAt())
                .updatedBy(exp.getUpdatedBy())
                .isDeleted(exp.getIsDeleted())
                .version(exp.getVersion())
                .history(exp.getHistory())
                .build();
    }

    @Override
    public PaginatedResponse<ExperienceDTO.ListItem> listExperiencesByUserSkill(
            Integer userSkillId, String sortBy, String sortDir, int page, int size) {

        userSkillRepo.findById(userSkillId)
                .orElseThrow(() -> new APIException(
                        ErrorEnum.RESOURCE_NOT_FOUND,
                        "Không tìm thấy UserSkill ID " + userSkillId
                ));

        Sort sort = Sort.by(sortBy == null || sortBy.isBlank() ? "startDate" : sortBy);
        sort = "asc".equalsIgnoreCase(sortDir) ? sort.ascending() : sort.descending();

        Pageable pageable = PageRequest.of(page, size, sort);

        Page<ExperienceEntity> pageData = experienceRepo
                .findByUserSkill_IdAndIsDeletedFalse(userSkillId, pageable);

        var items = pageData.getContent().stream()
                .map(e -> ExperienceDTO.ListItem.builder()
                        .id(e.getId())
                        .companyName(e.getCompanyName())
                        .roleTitle(e.getRoleTitle())
                        .startDate(e.getStartDate())
                        .endDate(e.getEndDate())
                        .isDeleted(e.getIsDeleted())
                        .build())
                .collect(Collectors.toList());

        return PaginatedResponse.<ExperienceDTO.ListItem>builder()
                .data(items)
                .currentPage(pageData.getNumber())
                .pageSize(pageData.getSize())
                .totalItems(pageData.getTotalElements())
                .totalPages(pageData.getTotalPages())
                .build();
    }

    @Override
    public PaginatedResponse<ExperienceDTO.ListItem> listExperiencesByUser(
            Integer userId, String sortBy, String sortDir, int page, int size) {

        Sort sort = Sort.by(sortBy == null || sortBy.isBlank() ? "startDate" : sortBy);
        sort = "asc".equalsIgnoreCase(sortDir) ? sort.ascending() : sort.descending();

        Pageable pageable = PageRequest.of(page, size, sort);

        Page<ExperienceEntity> pageData = experienceRepo
                .findByUserSkill_User_IdAndIsDeletedFalse(userId, pageable);

        var items = pageData.getContent().stream()
                .map(e -> ExperienceDTO.ListItem.builder()
                        .id(e.getId())
                        .companyName(e.getCompanyName())
                        .roleTitle(e.getRoleTitle())
                        .startDate(e.getStartDate())
                        .endDate(e.getEndDate())
                        .isDeleted(e.getIsDeleted())
                        .build())
                .collect(Collectors.toList());

        return PaginatedResponse.<ExperienceDTO.ListItem>builder()
                .data(items)
                .currentPage(pageData.getNumber())
                .pageSize(pageData.getSize())
                .totalItems(pageData.getTotalElements())
                .totalPages(pageData.getTotalPages())
                .build();
    }
}
