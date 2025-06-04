package com.chp.chpers.service;

import com.chp.chpers.dto.ProjectParticipationDTO;
import com.chp.chpers.model.PaginatedResponse; //

public interface ProjectParticipationService {

    Integer addProjectParticipation(ProjectParticipationDTO.CreateProjectParticipationRequest request);

    void updateProjectParticipation(Integer projectParticipationId, ProjectParticipationDTO.UpdateProjectParticipationRequest request);

    void deleteProjectParticipation(Integer projectParticipationId);

    ProjectParticipationDTO.ProjectParticipationDetail getProjectParticipationDetail(Integer projectParticipationId);

    PaginatedResponse<ProjectParticipationDTO.ProjectParticipationListItem> listProjectParticipationsByUser(
            Integer userId,
            int page,
            int size,
            String sortBy,
            String sortDir
    );
}