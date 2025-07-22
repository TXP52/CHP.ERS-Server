package com.chp.chpers.service.impl;

import com.chp.chpers.common.constant.ErrorEnum;
import com.chp.chpers.common.event.user.UserSkillVerifiedEvent;
import com.chp.chpers.common.exception.APIException;
import com.chp.chpers.dto.UserSkillDTO;
import com.chp.chpers.entity.UserEntity;
import com.chp.chpers.entity.UserSkillEntity;
import com.chp.chpers.entity.SkillEntity;
import com.chp.chpers.model.PaginatedResponse;
import com.chp.chpers.repository.UserRepository;
import com.chp.chpers.repository.UserSkillRepository;
import com.chp.chpers.repository.SkillRepository;
import com.chp.chpers.service.UserSkillService;
import com.chp.chpers.util.CommonUtils;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class UserSkillServiceImpl implements UserSkillService {

    private final UserSkillRepository userSkillRepo;
    private final UserRepository userRepo;
    private final SkillRepository skillRepo;
    private final ApplicationEventPublisher eventPublisher;

    @Override
    @Transactional
    public Integer addUserSkill(Integer userId, UserSkillDTO.CreateUSRequest dto) {
        // 1. Tìm user
        UserEntity user = userRepo.findById(userId)
                .orElseThrow(() -> new APIException(
                        ErrorEnum.RESOURCE_NOT_FOUND,
                        "Không tìm thấy user ID " + userId
                ));

        // 2. Tìm skill
        SkillEntity skill = skillRepo.findById(dto.skillId())
                .orElseThrow(() -> new APIException(
                        ErrorEnum.RESOURCE_NOT_FOUND,
                        "Không tìm thấy skill ID " + dto.skillId()
                ));

        // 3. Kiểm tra và xử lý trường hợp skill đã tồn tại (bao gồm cả bị xóa mềm)
        Optional<UserSkillEntity> existingUserSkillOpt = userSkillRepo.findByUser_IdAndSkill_Id(userId, dto.skillId());
        if (existingUserSkillOpt.isPresent()) {
            UserSkillEntity existing = existingUserSkillOpt.get();
            if (Boolean.TRUE.equals(existing.getIsDeleted())) {
                // Nếu tồn tại và bị xóa mềm, khôi phục lại
                existing.setIsDeleted(false);
                existing.setDescription(dto.description()); // Cập nhật mô tả
                existing.setUpdatedAt(LocalDateTime.now());
                existing.setUpdatedBy(CommonUtils.getCurrentUserName());
                userSkillRepo.save(existing);
                return existing.getId();
            } else {
                // Nếu tồn tại và CHƯA bị xóa mềm, báo lỗi trùng lặp
                throw new APIException(
                        ErrorEnum.INVALID_REQUEST,
                        "Người dùng đã sở hữu kỹ năng này"
                );
            }
        }

        // 4. Khởi tạo mới nếu chưa tồn tại
        UserSkillEntity us = UserSkillEntity.builder()
                .user(user)
                .skill(skill)
                .description(dto.description())
                .createdAt(LocalDateTime.now())
                .createdBy(CommonUtils.getCurrentUserName())
                .updatedAt(LocalDateTime.now())
                .updatedBy(CommonUtils.getCurrentUserName())
                .isDeleted(false)
                .version(1)
                .history(CommonUtils.MAPPER.createArrayNode())
                .build();

        userSkillRepo.save(us);
        return us.getId();
    }

    @Override
    @Transactional
    public void updateUserSkill(Integer id, UserSkillDTO.UpdateUSRequest dto) {
        UserSkillEntity us = userSkillRepo.findById(id)
                .orElseThrow(() -> new APIException(
                        ErrorEnum.RESOURCE_NOT_FOUND,
                        "Không tìm thấy UserSkill ID " + id
                ));

        // 1. Snapshot cũ vào history
        ObjectNode snap = CommonUtils.toUserSkillSnapshot(us);
        ArrayNode newHistory = CommonUtils.appendHistory(us.getHistory(), snap);
        us.setHistory(newHistory);

        // 2. Cập nhật
        us.setIsVerified(dto.isVerified());
        us.setDescription(dto.description());
        us.setUpdatedAt(LocalDateTime.now());
        us.setUpdatedBy(CommonUtils.getCurrentUserName());
        userSkillRepo.save(us);
        boolean wasVerified = us.getIsVerified() != null && us.getIsVerified();

        if (dto.isVerified() && !wasVerified) {
            eventPublisher.publishEvent(new UserSkillVerifiedEvent(this, id, CommonUtils.getCurrentUserName()));
        }
    }

    @Override
    @Transactional
    public void removeUserSkill(Integer id) {
        UserSkillEntity us = userSkillRepo.findById(id)
                .orElseThrow(() -> new APIException(
                        ErrorEnum.RESOURCE_NOT_FOUND,
                        "Không tìm thấy UserSkill ID " + id
                ));
        us.setIsDeleted(true);
        us.setUpdatedAt(LocalDateTime.now());
        us.setUpdatedBy(CommonUtils.getCurrentUserName());
        userSkillRepo.save(us);
    }

    @Override
    public UserSkillDTO.USDetail getUserSkillDetail(Integer id) {
        UserSkillEntity us = userSkillRepo.findById(id)
                .orElseThrow(() -> new APIException(
                        ErrorEnum.RESOURCE_NOT_FOUND,
                        "Không tìm thấy UserSkill ID " + id
                ));

        return UserSkillDTO.USDetail.builder()
                .id(us.getId())
                .userId(us.getUser().getId())
                .skillId(us.getSkill().getId())
                .skillName(us.getSkill().getName())
                .isVerified(us.getIsVerified())
                .description(us.getDescription())
                .createdAt(us.getCreatedAt())
                .createdBy(us.getCreatedBy())
                .updatedAt(us.getUpdatedAt())
                .updatedBy(us.getUpdatedBy())
                .build();
    }

    @Override
    public PaginatedResponse<UserSkillDTO.USListItem> listUserSkillsByUser(
            Integer userId, String search, String sortBy, String sortDir, int page, int size) {

        // 1. Đảm bảo user tồn tại
        userRepo.findById(userId)
                .orElseThrow(() -> new APIException(
                        ErrorEnum.RESOURCE_NOT_FOUND,
                        "Không tìm thấy user ID " + userId
                ));

        // 2. Xây sort
        Sort sort = Sort.by(sortBy == null || sortBy.isBlank() ? "skill.name" : sortBy);
        sort = "asc".equalsIgnoreCase(sortDir) ? sort.ascending() : sort.descending();

        // 3. Pageable
        Pageable pageable = PageRequest.of(page, size, sort);

        // 4. Query: tìm userSkill chưa xóa, skill.name chứa search (ignoreCase)
        Page<UserSkillEntity> pageData =
                userSkillRepo.findByUser_IdAndIsDeletedFalseAndSkill_NameContainingIgnoreCase(
                        userId, search == null ? "" : search, pageable);

        // 5. Map sang DTO
        var items = pageData.getContent().stream()
                .map(us -> UserSkillDTO.USListItem.builder()
                        .id(us.getId())
                        .skillId(us.getSkill().getId())
                        .skillName(us.getSkill().getName())
                        .isVerified(us.getIsVerified())
                        .description(us.getDescription())
                        .build())
                .collect(Collectors.toList());

        // 6. Trả về PaginatedResponse
        return PaginatedResponse.<UserSkillDTO.USListItem>builder()
                .data(items)
                .currentPage(pageData.getNumber())
                .pageSize(pageData.getSize())
                .totalItems(pageData.getTotalElements())
                .totalPages(pageData.getTotalPages())
                .build();
    }
}
