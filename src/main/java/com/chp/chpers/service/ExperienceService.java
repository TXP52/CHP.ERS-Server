package com.chp.chpers.service;

import com.chp.chpers.dto.ExperienceDTO;
import com.chp.chpers.model.PaginatedResponse;

public interface ExperienceService {
    Integer createExperience(ExperienceDTO.CreateExperienceRequest dto);
    void updateExperience(Integer id, ExperienceDTO.UpdateExperienceRequest dto);
    void deleteExperience(Integer id);
    ExperienceDTO.ExperienceDetail getExperienceDetail(Integer id);

    // List theo userSkill
    PaginatedResponse<ExperienceDTO.ExperienceListItem> listExperiencesByUserSkill(
            Integer userSkillId,
            String sortBy,
            String sortDir,
            int page,
            int size
    );

    // List theo user
    PaginatedResponse<ExperienceDTO.ExperienceListItem> listExperiencesByUser(
            Integer userId,
            String sortBy,
            String sortDir,
            int page,
            int size
    );
}
