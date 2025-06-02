package com.chp.chpers.service.impl;

import com.chp.chpers.common.constant.ErrorEnum;
import com.chp.chpers.common.exception.APIException;
import com.chp.chpers.dto.UserSkillDTO;
import com.chp.chpers.entity.UserEntity;
import com.chp.chpers.entity.UserSkillEntity;
import com.chp.chpers.entity.SkillEntity;
import com.chp.chpers.repository.UserRepository;
import com.chp.chpers.repository.UserSkillRepository;
import com.chp.chpers.repository.SkillRepository;
import com.chp.chpers.service.UserSkillService;
import com.chp.chpers.util.CommonUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class UserSkillServiceImpl implements UserSkillService {

    private final UserSkillRepository userSkillRepo;
    private final UserRepository userRepo;
    private final SkillRepository skillRepo;

    @Override
    public Integer addUserSkill(Integer userId, UserSkillDTO.CreateRequest dto) {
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

        // 3. Kiểm tra đã có mapping chưa
        UserSkillEntity existing = userSkillRepo.findByUser_IdAndSkill_Id(userId, dto.skillId());
        if (existing != null) {
            throw new APIException(
                    ErrorEnum.INVALID_REQUEST,
                    "Người dùng đã sở hữu kỹ năng này"
            );
        }

        // 4. Tạo mapping mới
        UserSkillEntity us = UserSkillEntity.builder()
                .user(user)
                .skill(skill)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .updatedBy(CommonUtils.getCurrentUserName())
                .build();

        userSkillRepo.save(us);
        return us.getId();
    }

    @Override
    public void updateUserSkill(Integer id, UserSkillDTO.UpdateRequest dto) {
        UserSkillEntity us = userSkillRepo.findById(id)
                .orElseThrow(() -> new APIException(
                        ErrorEnum.RESOURCE_NOT_FOUND,
                        "Không tìm thấy UserSkill ID " + id
                ));
        us.setUpdatedAt(LocalDateTime.now());
        us.setUpdatedBy(CommonUtils.getCurrentUserName());
        userSkillRepo.save(us);
    }

    @Override
    public void removeUserSkill(Integer id) {
        UserSkillEntity us = userSkillRepo.findById(id)
                .orElseThrow(() -> new APIException(
                        ErrorEnum.RESOURCE_NOT_FOUND,
                        "Không tìm thấy UserSkill ID " + id
                ));
        userSkillRepo.delete(us);
    }

    @Override
    public UserSkillDTO.Detail getUserSkillDetail(Integer id) {
        UserSkillEntity us = userSkillRepo.findById(id)
                .orElseThrow(() -> new APIException(
                        ErrorEnum.RESOURCE_NOT_FOUND,
                        "Không tìm thấy UserSkill ID " + id
                ));

        return new UserSkillDTO.Detail(
                us.getId(),
                us.getUser().getId(),
                us.getSkill().getId(),
                us.getSkill().getName(),
                us.getDescription()
        );
    }

    @Override
    public UserSkillDTO.ListResponse listUserSkillsByUser(Integer userId) {
        // Kiểm tra user tồn tại
        userRepo.findById(userId)
                .orElseThrow(() -> new APIException(
                        ErrorEnum.RESOURCE_NOT_FOUND,
                        "Không tìm thấy user ID " + userId
                ));

        var list = userSkillRepo.findByUser_Id(userId).stream()
                .map(us -> new UserSkillDTO.ListItem(
                        us.getId(),
                        us.getSkill().getId(),
                        us.getSkill().getName(),
                        us.getDescription()
                ))
                .collect(Collectors.toList());
        return new UserSkillDTO.ListResponse(list);
    }
}
