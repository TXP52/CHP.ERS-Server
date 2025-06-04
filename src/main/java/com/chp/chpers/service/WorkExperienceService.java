package com.chp.chpers.service;

import com.chp.chpers.dto.WorkExperienceDTO;
import com.chp.chpers.model.PaginatedResponse; //

public interface WorkExperienceService {

    Integer addWorkExperience(WorkExperienceDTO.CreateWorkExperienceRequest request);

    void updateWorkExperience(Integer workExperienceId, WorkExperienceDTO.UpdateWorkExperienceRequest request);

    void deleteWorkExperience(Integer workExperienceId);

    WorkExperienceDTO.WorkExperienceDetail getWorkExperienceDetail(Integer workExperienceId);

    PaginatedResponse<WorkExperienceDTO.WorkExperienceListItem> listWorkExperiencesByUser(
            Integer userId,
            int page,
            int size,
            String sortBy,
            String sortDir
    );
}