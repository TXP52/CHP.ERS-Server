package com.chp.chpers.service.impl;

import com.chp.chpers.common.constant.ErrorEnum;
import com.chp.chpers.common.exception.APIException;
import com.chp.chpers.dto.SkillDTO;
import com.chp.chpers.entity.SkillEntity;
import com.chp.chpers.repository.SkillRepository;
import com.chp.chpers.service.SkillService;
import com.chp.chpers.util.CommonUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class SkillServiceImpl implements SkillService {

    private final SkillRepository skillRepo;

    @Override
    public Integer createSkill(SkillDTO.CreateRequest dto) {
        // Kiểm tra tên skill đã tồn tại chưa
        if (skillRepo.findByName(dto.name()) != null) {
            throw new APIException(
                    ErrorEnum.INVALID_REQUEST,
                    "Kỹ năng '" + dto.name() + "' đã tồn tại"
            );
        }

        SkillEntity skill = SkillEntity.builder()
                .name(dto.name())
                .description(dto.description())
                .build();

        // Nếu muốn track createdAt / createdBy, thêm ở đây:
        // skill.setCreatedAt(LocalDateTime.now());
        // skill.setCreatedBy(CommonUtils.getCurrentUserName());

        skillRepo.save(skill);
        return skill.getId();
    }

    @Override
    public void updateSkill(Integer id, SkillDTO.UpdateRequest dto) {
        SkillEntity skill = skillRepo.findById(id)
                .orElseThrow(() -> new APIException(
                        ErrorEnum.RESOURCE_NOT_FOUND,
                        "Không tìm thấy kỹ năng ID " + id
                ));
        skill.setName(dto.name());
        skill.setDescription(dto.description());
        // skill.setUpdatedAt(LocalDateTime.now());
        // skill.setUpdatedBy(CommonUtils.getCurrentUserName());
        skillRepo.save(skill);
    }

    @Override
    public void deleteSkill(Integer id) {
        SkillEntity skill = skillRepo.findById(id)
                .orElseThrow(() -> new APIException(
                        ErrorEnum.RESOURCE_NOT_FOUND,
                        "Không tìm thấy kỹ năng ID " + id
                ));
        skillRepo.delete(skill);
    }

    @Override
    public SkillDTO.Detail getSkillDetail(Integer id) {
        SkillEntity skill = skillRepo.findById(id)
                .orElseThrow(() -> new APIException(
                        ErrorEnum.RESOURCE_NOT_FOUND,
                        "Không tìm thấy kỹ năng ID " + id
                ));
        return new SkillDTO.Detail(
                skill.getId(),
                skill.getName(),
                skill.getDescription()
        );
    }

    @Override
    public SkillDTO.ListResponse listSkills() {
        var list = skillRepo.findAll().stream()
                .map(s -> new SkillDTO.ListItem(
                        s.getId(),
                        s.getName()
                ))
                .collect(Collectors.toList());
        return new SkillDTO.ListResponse(list);
    }
}
