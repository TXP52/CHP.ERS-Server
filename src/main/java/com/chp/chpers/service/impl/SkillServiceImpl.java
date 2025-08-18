package com.chp.chpers.service.impl;

import com.chp.chpers.common.constant.ErrorEnum;
import com.chp.chpers.common.exception.APIException;
import com.chp.chpers.dto.SkillDTO;
import com.chp.chpers.entity.SkillEntity;
import com.chp.chpers.model.PaginatedResponse;
import com.chp.chpers.repository.SkillRepository;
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
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class SkillServiceImpl implements SkillService {

    private final SkillRepository skillRepo;

    // chp-cdc/chp-ers.server/CHP-CDC-CHP-ERS.Server-ac25f20a62993c9aa0689285f31f774d9a9f2b1c/src/main/java/com/chp/chpers/service/impl/SkillServiceImpl.java

    @Override
    @Transactional
    public Integer createSkill(SkillDTO.CreateSkillRequest dto) {
        Optional<SkillEntity> existingSkillOpt = skillRepo.findByNameIgnoreCase(dto.name());

        if (existingSkillOpt.isPresent()) {
            SkillEntity existingSkill = existingSkillOpt.get();
            if (Boolean.TRUE.equals(existingSkill.getIsDeleted())) {
                // Khôi phục skill đã bị xóa
                existingSkill.setIsDeleted(false);
                existingSkill.setDescription(dto.description());
                existingSkill.setUpdatedAt(LocalDateTime.now());
                existingSkill.setUpdatedBy(CommonUtils.getCurrentUserName());
                skillRepo.save(existingSkill);
                return existingSkill.getId();
            } else {
                throw new APIException(
                        ErrorEnum.SKILL_EXIST,
                        "Kỹ năng '" + dto.name() + "' đã tồn tại"
                );
            }
        }

        // Tạo mới nếu chưa tồn tại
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

        // Kiểm tra không trùng tên (có thể add thêm nếu cần)
        if (skillRepo.findByIsDeletedFalseAndNameContainingIgnoreCase(dto.name(), Pageable.ofSize(1))
                .hasContent()) {
            throw new APIException(
                    ErrorEnum.SKILL_EXIST,
                    "Kỹ năng '" + dto.name() + "' đã tồn tại"
            );
        }

        // 1. Tạo snapshot cũ vào history
        ObjectNode snap = CommonUtils.toSkillSnapshot(skill);
        ArrayNode newHistory = CommonUtils.appendHistory(skill.getHistory(), snap);
        skill.setHistory(newHistory);

        // 2. Cập nhật field
        skill.setName(dto.name());
        skill.setDescription(dto.description());
        skill.setUpdatedAt(LocalDateTime.now());
        skill.setUpdatedBy(CommonUtils.getCurrentUserName());
        // version sẽ tự tăng khi flush nhờ @Version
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

        // 1. Xác định sort
        Sort sort = Sort.by(sortBy == null || sortBy.isBlank() ? "name" : sortBy);
        sort = "asc".equalsIgnoreCase(sortDir) ? sort.ascending() : sort.descending();

        // 2. Pageable
        Pageable pageable = PageRequest.of(page, size, sort);

        // 3. Query
        Page<SkillEntity> pageData = skillRepo.findByIsDeletedFalseAndNameContainingIgnoreCase(
                search == null ? "" : search, pageable);

        List<SkillDTO.SkillListItem> items = pageData.getContent().stream()
                .map(s -> SkillDTO.SkillListItem.builder()
                        .id(s.getId())
                        .name(s.getName())
                        .description(s.getDescription())
                        .build())
                .collect(Collectors.toList());

        // 4. Trả về PaginatedResponse
        return PaginatedResponse.<SkillDTO.SkillListItem>builder()
                .data(items)
                .currentPage(pageData.getNumber())
                .pageSize(pageData.getSize())
                .totalItems(pageData.getTotalElements())
                .totalPages(pageData.getTotalPages())
                .build();
    }
}
