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
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class SkillServiceImpl implements SkillService {

    private final SkillRepository skillRepo;

    @Override
    @Transactional
    public Integer createSkill(SkillDTO.CreateRequest dto) {
        // Kiểm tra không trùng tên (có thể add thêm nếu cần)
        if (skillRepo.findByIsDeletedFalseAndNameContainingIgnoreCase(dto.name(), Pageable.ofSize(1))
                .hasContent()) {
            throw new APIException(
                    ErrorEnum.INVALID_REQUEST,
                    "Kỹ năng '" + dto.name() + "' đã tồn tại"
            );
        }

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
    public void updateSkill(Integer id, SkillDTO.UpdateRequest dto) {
        SkillEntity skill = skillRepo.findById(id)
                .orElseThrow(() -> new APIException(
                        ErrorEnum.RESOURCE_NOT_FOUND,
                        "Không tìm thấy kỹ năng ID " + id
                ));

        // 1. Tạo snapshot cũ vào history
        ObjectNode snap = CommonUtils.MAPPER.createObjectNode();
        snap.put("name", skill.getName());
        snap.put("description", skill.getDescription());
        snap.put("updatedAt", skill.getUpdatedAt() != null ? skill.getUpdatedAt().toString() : null);
        snap.put("updatedBy", skill.getUpdatedBy());
        snap.put("version", skill.getVersion());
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
    public SkillDTO.Detail getSkillDetail(Integer id) {
        SkillEntity skill = skillRepo.findById(id)
                .orElseThrow(() -> new APIException(
                        ErrorEnum.RESOURCE_NOT_FOUND,
                        "Không tìm thấy kỹ năng ID " + id
                ));
        return SkillDTO.Detail.builder()
                .id(skill.getId())
                .name(skill.getName())
                .description(skill.getDescription())
                .createdAt(skill.getCreatedAt())
                .createdBy(skill.getCreatedBy())
                .updatedAt(skill.getUpdatedAt())
                .updatedBy(skill.getUpdatedBy())
                .version(skill.getVersion())
                .history(skill.getHistory())
                .build();
    }

    @Override
    public PaginatedResponse<SkillDTO.ListItem> listSkills(
            String search, String sortBy, String sortDir, int page, int size) {

        // 1. Xác định sort
        Sort sort = Sort.by(sortBy == null || sortBy.isBlank() ? "name" : sortBy);
        sort = "asc".equalsIgnoreCase(sortDir) ? sort.ascending() : sort.descending();

        // 2. Pageable
        Pageable pageable = PageRequest.of(page, size, sort);

        // 3. Query
        Page<SkillEntity> pageData = skillRepo.findByIsDeletedFalseAndNameContainingIgnoreCase(
                search == null ? "" : search, pageable);

        List<SkillDTO.ListItem> items = pageData.getContent().stream()
                .map(s -> SkillDTO.ListItem.builder()
                        .id(s.getId())
                        .name(s.getName())
                        .build())
                .collect(Collectors.toList());

        // 4. Trả về PaginatedResponse
        return PaginatedResponse.<SkillDTO.ListItem>builder()
                .data(items)
                .currentPage(pageData.getNumber())
                .pageSize(pageData.getSize())
                .totalItems(pageData.getTotalElements())
                .totalPages(pageData.getTotalPages())
                .build();
    }
}
