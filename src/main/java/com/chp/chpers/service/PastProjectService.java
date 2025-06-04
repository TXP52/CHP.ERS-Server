package com.chp.chpers.service;

import com.chp.chpers.dto.PastProjectDTO;
import com.chp.chpers.model.PaginatedResponse;

public interface PastProjectService {
    Integer createProject(PastProjectDTO.CreateProjectRequest dto);
    void updateProject(Integer id, PastProjectDTO.UpdateProjectRequest dto);
    void deleteProject(Integer id);
    PastProjectDTO.ProjectDetail getProjectDetail(Integer id);
    PaginatedResponse<PastProjectDTO.ProjectListItem> listProjectsByUser(
            Integer userId,
            String sortBy,
            String sortDir,
            int page,
            int size
    );
}
