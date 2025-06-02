package com.chp.chpers.service;

import com.chp.chpers.dto.ExperienceDTO;

import java.util.List;

public interface ExperienceService {
    Integer createExperience(ExperienceDTO.CreateRequest dto);
    void updateExperience(Integer id, ExperienceDTO.UpdateRequest dto);
    void deleteExperience(Integer id);
    ExperienceDTO.Detail getExperienceDetail(Integer id);
    ExperienceDTO.ListResponse listExperiencesByUserSkill(Integer userSkillId);
    ExperienceDTO.ListResponse listExperiencesByUser(Integer userId);
}
