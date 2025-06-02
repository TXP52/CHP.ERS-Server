package com.chp.chpers.service.impl;

import com.chp.chpers.common.constant.ErrorEnum;
import com.chp.chpers.common.exception.APIException;
import com.chp.chpers.dto.ExperienceDTO;
import com.chp.chpers.entity.ExperienceEntity;
import com.chp.chpers.entity.UserSkillEntity;
import com.chp.chpers.repository.ExperienceRepository;
import com.chp.chpers.repository.UserSkillRepository;
import com.chp.chpers.service.ExperienceService;
import com.chp.chpers.util.CommonUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ExperienceServiceImpl implements ExperienceService {

    private final ExperienceRepository experienceRepo;
    private final UserSkillRepository userSkillRepo;

    @Override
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
                .startDate(dto.startDate())
                .endDate(dto.endDate())
                .description(dto.description())
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .updatedBy(CommonUtils.getCurrentUserName())
                .build();

        experienceRepo.save(exp);
        return exp.getId();
    }

    @Override
    public void updateExperience(Integer id, ExperienceDTO.UpdateRequest dto) {
        ExperienceEntity exp = experienceRepo.findById(id)
                .orElseThrow(() -> new APIException(
                        ErrorEnum.RESOURCE_NOT_FOUND,
                        "Không tìm thấy Experience ID " + id
                ));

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
        exp.setStartDate(dto.startDate());
        exp.setEndDate(dto.endDate());
        exp.setDescription(dto.description());
        exp.setUpdatedAt(LocalDateTime.now());
        exp.setUpdatedBy(CommonUtils.getCurrentUserName());

        experienceRepo.save(exp);
    }

    @Override
    public void deleteExperience(Integer id) {
        ExperienceEntity exp = experienceRepo.findById(id)
                .orElseThrow(() -> new APIException(
                        ErrorEnum.RESOURCE_NOT_FOUND,
                        "Không tìm thấy Experience ID " + id
                ));
        experienceRepo.delete(exp);
    }

    @Override
    public ExperienceDTO.Detail getExperienceDetail(Integer id) {
        ExperienceEntity exp = experienceRepo.findById(id)
                .orElseThrow(() -> new APIException(
                        ErrorEnum.RESOURCE_NOT_FOUND,
                        "Không tìm thấy Experience ID " + id
                ));

        Integer userId = null;
        Integer skillId = null;
        if (exp.getUserSkill() != null) {
            userId = exp.getUserSkill().getUser().getId();
            skillId = exp.getUserSkill().getSkill().getId();
        }

        return new ExperienceDTO.Detail(
                exp.getId(),
                exp.getUserSkill() != null ? exp.getUserSkill().getId() : null,
                userId,
                skillId,
                exp.getCompanyName(),
                exp.getRoleTitle(),
                exp.getStartDate(),
                exp.getEndDate(),
                exp.getDescription()
        );
    }

    @Override
    public ExperienceDTO.ListResponse listExperiencesByUserSkill(Integer userSkillId) {
        // Kiểm tra userSkill tồn tại
        userSkillRepo.findById(userSkillId)
                .orElseThrow(() -> new APIException(
                        ErrorEnum.RESOURCE_NOT_FOUND,
                        "Không tìm thấy UserSkill ID " + userSkillId
                ));

        var list = experienceRepo.findByUserSkill_Id(userSkillId).stream()
                .map(e -> new ExperienceDTO.ListItem(
                        e.getId(),
                        e.getCompanyName(),
                        e.getRoleTitle(),
                        e.getStartDate(),
                        e.getEndDate()
                ))
                .collect(Collectors.toList());
        return new ExperienceDTO.ListResponse(list);
    }

    @Override
    public ExperienceDTO.ListResponse listExperiencesByUser(Integer userId) {
        var list = experienceRepo.findByUserSkill_User_Id(userId).stream()
                .map(e -> new ExperienceDTO.ListItem(
                        e.getId(),
                        e.getCompanyName(),
                        e.getRoleTitle(),
                        e.getStartDate(),
                        e.getEndDate()
                ))
                .collect(Collectors.toList());
        return new ExperienceDTO.ListResponse(list);
    }
}
