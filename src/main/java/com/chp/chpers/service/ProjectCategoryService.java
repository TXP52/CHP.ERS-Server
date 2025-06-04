package com.chp.chpers.service;

import com.chp.chpers.dto.ProjectCategoryDTO;
import com.chp.chpers.model.PaginatedResponse;

import java.util.List;

public interface ProjectCategoryService {

    Integer createProjectCategory(ProjectCategoryDTO.CreateProjectCategoryRequest request);

    void updateProjectCategory(Integer categoryId, ProjectCategoryDTO.UpdateProjectCategoryRequest request);

    void deleteProjectCategory(Integer categoryId);

    ProjectCategoryDTO.ProjectCategoryDetail getProjectCategoryDetail(Integer categoryId);

    // Lấy danh sách không phân trang (cho dropdown chẳng hạn)
    List<ProjectCategoryDTO.ProjectCategoryListItem> listAllProjectCategories();

    // Lấy danh sách có phân trang và tìm kiếm
    PaginatedResponse<ProjectCategoryDTO.ProjectCategoryListItem> listProjectCategories(
            String search, int page, int size, String sortBy, String sortDir
    );
}