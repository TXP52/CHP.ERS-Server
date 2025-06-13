package com.chp.chpers.service;

import com.chp.chpers.dto.CompanyDTO;
import com.chp.chpers.dto.ProjectDTO;

public interface ProjectService {
    Integer createProject(ProjectDTO.CreateProjectRequest dto);
    void updateProject(Integer id, ProjectDTO.UpdateProjectRequest dto);  // thêm param id
    void disableProject(Integer id);
    ProjectDTO.ProjectDetail getProjectDetail(Integer id);
    ProjectDTO.ProjectListResponse listProjects();
}
