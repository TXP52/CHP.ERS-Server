package com.chp.chpers.service;

import com.chp.chpers.dto.ExperienceDTO;
import com.chp.chpers.model.PaginatedResponse;

public interface ExperienceService {
    Integer createExperience(ExperienceDTO.CreateRequest dto);
    void updateExperience(Integer id, ExperienceDTO.UpdateRequest dto);
    void deleteExperience(Integer id);
    ExperienceDTO.Detail getExperienceDetail(Integer id);

    // List theo userSkill
    PaginatedResponse<ExperienceDTO.ListItem> listExperiencesByUserSkill(
            Integer userSkillId,
            String sortBy,
            String sortDir,
            int page,
            int size
    );

    // List theo user
    PaginatedResponse<ExperienceDTO.ListItem> listExperiencesByUser(
            Integer userId,
            String sortBy,
            String sortDir,
            int page,
            int size
    );
}
