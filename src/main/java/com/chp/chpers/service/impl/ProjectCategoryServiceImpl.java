package com.chp.chpers.service.impl;

import com.chp.chpers.common.constant.ErrorEnum;
import com.chp.chpers.common.exception.APIException;
import com.chp.chpers.dto.ProjectCategoryDTO;
import com.chp.chpers.entity.ProjectCategoryEntity;
import com.chp.chpers.model.PaginatedResponse;
import com.chp.chpers.repository.ProjectCategoryRepository;
import com.chp.chpers.service.ProjectCategoryService;
import com.chp.chpers.util.CommonUtils;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ProjectCategoryServiceImpl implements ProjectCategoryService {

    private final ProjectCategoryRepository projectCategoryRepo;

    // Hàm snapshot này nên được đặt trong CommonUtils.java
    private ObjectNode toProjectCategorySnapshot(ProjectCategoryEntity pc) {
        ObjectNode node = CommonUtils.MAPPER.createObjectNode();
        if (pc == null) return node;
        node.put("projectName", pc.getProjectName());
        node.put("constructionLevel", pc.getConstructionLevel());
        node.put("projectType", pc.getProjectType());
        node.put("description", pc.getDescription());
        node.put("updatedAt", LocalDateTime.now().toString());
        node.put("updatedBy", CommonUtils.getCurrentUserName());
        node.put("version", pc.getVersion());
        return node;
    }

    @Override
    @Transactional
    public Integer createProjectCategory(ProjectCategoryDTO.CreateProjectCategoryRequest request) {
        // Có thể thêm kiểm tra trùng tên nếu cần
        // projectCategoryRepo.findByProjectNameAndIsDeletedFalse(request.projectName()).ifPresent(e -> {
        // throw new APIException(ErrorEnum.DUPLICATE_ENTRY, "Tên loại dự án đã tồn tại");
        // });

        ProjectCategoryEntity category = ProjectCategoryEntity.builder()
                .projectName(request.projectName())
                .constructionLevel(request.constructionLevel())
                .projectType(request.projectType())
                .description(request.description())
                .createdAt(LocalDateTime.now())
                .createdBy(CommonUtils.getCurrentUserName())
                .updatedAt(LocalDateTime.now())
                .updatedBy(CommonUtils.getCurrentUserName())
                .isDeleted(false)
                .version(1)
                .history(CommonUtils.MAPPER.createArrayNode())
                .build();
        ProjectCategoryEntity saved = projectCategoryRepo.save(category);
        return saved.getId();
    }

    @Override
    @Transactional
    public void updateProjectCategory(Integer categoryId, ProjectCategoryDTO.UpdateProjectCategoryRequest request) {
        ProjectCategoryEntity category = projectCategoryRepo.findById(categoryId)
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "ProjectCategory ID không tìm thấy: " + categoryId));

        // Snapshot
        ObjectNode snapshot = toProjectCategorySnapshot(category);
        ArrayNode newHistory = CommonUtils.appendHistory(category.getHistory(), snapshot);
        category.setHistory(newHistory);

        // Update
        category.setProjectName(request.projectName());
        category.setConstructionLevel(request.constructionLevel());
        category.setProjectType(request.projectType());
        category.setDescription(request.description());
        category.setUpdatedAt(LocalDateTime.now());
        category.setUpdatedBy(CommonUtils.getCurrentUserName());

        projectCategoryRepo.save(category);
    }

    @Override
    @Transactional
    public void deleteProjectCategory(Integer categoryId) {
        ProjectCategoryEntity category = projectCategoryRepo.findById(categoryId)
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "ProjectCategory ID không tìm thấy: " + categoryId));

        // Snapshot
        ObjectNode snapshot = toProjectCategorySnapshot(category);
        ArrayNode newHistory = CommonUtils.appendHistory(category.getHistory(), snapshot);
        category.setHistory(newHistory);

        category.setIsDeleted(true);
        category.setUpdatedAt(LocalDateTime.now());
        category.setUpdatedBy(CommonUtils.getCurrentUserName());
        projectCategoryRepo.save(category);
    }

    @Override
    public ProjectCategoryDTO.ProjectCategoryDetail getProjectCategoryDetail(Integer categoryId) {
        ProjectCategoryEntity pc = projectCategoryRepo.findById(categoryId)
                .filter(c -> !Boolean.TRUE.equals(c.getIsDeleted()))
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "ProjectCategory ID không tìm thấy: " + categoryId));

        return ProjectCategoryDTO.ProjectCategoryDetail.builder()
                .id(pc.getId())
                .projectName(pc.getProjectName())
                .constructionLevel(pc.getConstructionLevel())
                .projectType(pc.getProjectType())
                .description(pc.getDescription())
                .createdAt(pc.getCreatedAt())
                .createdBy(pc.getCreatedBy())
                .updatedAt(pc.getUpdatedAt())
                .updatedBy(pc.getUpdatedBy())
                .version(pc.getVersion())
                .build();
    }

    @Override
    public List<ProjectCategoryDTO.ProjectCategoryListItem> listAllProjectCategories() {
        return projectCategoryRepo.findByIsDeletedFalse().stream()
                .map(pc -> ProjectCategoryDTO.ProjectCategoryListItem.builder()
                        .id(pc.getId())
                        .projectName(pc.getProjectName())
                        .projectType(pc.getProjectType())
                        .description(pc.getDescription())
                        .build())
                .collect(Collectors.toList());
    }


    @Override
    public PaginatedResponse<ProjectCategoryDTO.ProjectCategoryListItem> listProjectCategories(
            String search, int page, int size, String sortBy, String sortDir) {

        Sort sort = Sort.by(sortBy == null || sortBy.isBlank() ? "projectName" : sortBy);
        sort = "asc".equalsIgnoreCase(sortDir) ? sort.ascending() : sort.descending();
        Pageable pageable = PageRequest.of(page, size, sort);

        Page<ProjectCategoryEntity> pageData = projectCategoryRepo.findByIsDeletedFalseAndProjectNameContainingIgnoreCase(
                search == null ? "" : search, pageable
        );

        var items = pageData.getContent().stream()
                .map(pc -> ProjectCategoryDTO.ProjectCategoryListItem.builder()
                        .id(pc.getId())
                        .projectName(pc.getProjectName())
                        .projectType(pc.getProjectType())
                        .description(pc.getDescription())
                        .build())
                .collect(Collectors.toList());

        return PaginatedResponse.<ProjectCategoryDTO.ProjectCategoryListItem>builder()
                .data(items)
                .currentPage(pageData.getNumber())
                .pageSize(pageData.getSize())
                .totalItems(pageData.getTotalElements())
                .totalPages(pageData.getTotalPages())
                .build();
    }
}