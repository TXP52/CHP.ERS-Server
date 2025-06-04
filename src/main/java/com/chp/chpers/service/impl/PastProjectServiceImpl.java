package com.chp.chpers.service.impl;

import com.chp.chpers.common.constant.ErrorEnum;
import com.chp.chpers.common.exception.APIException;
import com.chp.chpers.dto.PastProjectDTO;
import com.chp.chpers.entity.PastProjectEntity;
import com.chp.chpers.entity.ExperienceEntity;
import com.chp.chpers.entity.UserEntity;
import com.chp.chpers.model.PaginatedResponse;
import com.chp.chpers.repository.PastProjectRepository;
import com.chp.chpers.repository.ExperienceRepository;
import com.chp.chpers.repository.UserRepository;
import com.chp.chpers.service.PastProjectService;
import com.chp.chpers.util.CommonUtils;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PastProjectServiceImpl implements PastProjectService {

    private final PastProjectRepository projectRepo;
    private final ExperienceRepository experienceRepo;
    private final UserRepository userRepo;

    @Override
    @Transactional
    public Integer createProject(PastProjectDTO.CreateProjectRequest dto) {
        UserEntity user = userRepo.findById(dto.userId())
                .orElseThrow(() -> new APIException(
                        ErrorEnum.RESOURCE_NOT_FOUND,
                        "Không tìm thấy user ID " + dto.userId()
                ));

        ExperienceEntity exp = null;
        if (dto.experienceId() != null) {
            exp = experienceRepo.findById(dto.experienceId())
                    .orElseThrow(() -> new APIException(
                            ErrorEnum.RESOURCE_NOT_FOUND,
                            "Không tìm thấy Experience ID " + dto.experienceId()
                    ));
        }

        PastProjectEntity project = PastProjectEntity.builder()
                .user(user)
                .experience(exp)
                .companyName(dto.companyName())
                .projectName(dto.projectName())
                .roleTitle(dto.roleTitle())
                .constructionLevel(dto.constructionLevel())
                .projectType(dto.projectType())
                .startDate(dto.startDate())
                .endDate(dto.endDate())
                .description(dto.description())
                .createdAt(LocalDateTime.now())
                .createdBy(CommonUtils.getCurrentUserName())
                .updatedAt(LocalDateTime.now())
                .updatedBy(CommonUtils.getCurrentUserName())
                .isDeleted(false)
                .version(1)
                .history(CommonUtils.MAPPER.createArrayNode())
                .build();

        projectRepo.save(project);
        return project.getId();
    }

    @Override
    @Transactional
    public void updateProject(Integer id, PastProjectDTO.UpdateProjectRequest dto) {
        PastProjectEntity project = projectRepo.findById(id)
                .orElseThrow(() -> new APIException(
                        ErrorEnum.RESOURCE_NOT_FOUND,
                        "Không tìm thấy Project ID " + id
                ));

        UserEntity user = userRepo.findById(dto.userId())
                .orElseThrow(() -> new APIException(
                        ErrorEnum.RESOURCE_NOT_FOUND,
                        "Không tìm thấy user ID " + dto.userId()
                ));

        ObjectNode snap = CommonUtils.toPastProjectSnapshot(project);
        ArrayNode newHistory = CommonUtils.appendHistory(project.getHistory(), snap);
        project.setHistory(newHistory);

        ExperienceEntity exp = null;
        if (dto.experienceId() != null) {
            exp = experienceRepo.findById(dto.experienceId())
                    .orElseThrow(() -> new APIException(
                            ErrorEnum.RESOURCE_NOT_FOUND,
                            "Không tìm thấy Experience ID " + dto.experienceId()
                    ));
        }

        project.setUser(user);
        project.setExperience(exp);
        project.setCompanyName(dto.companyName());
        project.setProjectName(dto.projectName());
        project.setRoleTitle(dto.roleTitle());
        project.setConstructionLevel(dto.constructionLevel());
        project.setProjectType(dto.projectType());
        project.setStartDate(dto.startDate());
        project.setEndDate(dto.endDate());
        project.setDescription(dto.description());
        project.setUpdatedAt(LocalDateTime.now());
        project.setUpdatedBy(CommonUtils.getCurrentUserName());

        projectRepo.save(project);
    }

    @Override
    @Transactional
    public void deleteProject(Integer id) {
        PastProjectEntity project = projectRepo.findById(id)
                .orElseThrow(() -> new APIException(
                        ErrorEnum.RESOURCE_NOT_FOUND,
                        "Không tìm thấy Project ID " + id
                ));
        project.setIsDeleted(true);
        project.setUpdatedAt(LocalDateTime.now());
        project.setUpdatedBy(CommonUtils.getCurrentUserName());
        projectRepo.save(project);
    }

    @Override
    public PastProjectDTO.ProjectDetail getProjectDetail(Integer id) {
        PastProjectEntity p = projectRepo.findById(id)
                .orElseThrow(() -> new APIException(
                        ErrorEnum.RESOURCE_NOT_FOUND,
                        "Không tìm thấy Project ID " + id
                ));

        return PastProjectDTO.ProjectDetail.builder()
                .id(p.getId())
                .userId(p.getUser() != null ? p.getUser().getId() : null)
                .experienceId(p.getExperience() != null ? p.getExperience().getId() : null)
                .companyName(p.getCompanyName())
                .projectName(p.getProjectName())
                .roleTitle(p.getRoleTitle())
                .constructionLevel(p.getConstructionLevel())
                .projectType(p.getProjectType())
                .startDate(p.getStartDate())
                .endDate(p.getEndDate())
                .description(p.getDescription())
                .createdAt(p.getCreatedAt())
                .createdBy(p.getCreatedBy())
                .updatedAt(p.getUpdatedAt())
                .updatedBy(p.getUpdatedBy())
                .build();
    }

    @Override
    public PaginatedResponse<PastProjectDTO.ProjectListItem> listProjectsByUser(
            Integer userId, String sortBy, String sortDir, int page, int size) {

        Sort sort = Sort.by(sortBy == null || sortBy.isBlank() ? "startDate" : sortBy);
        sort = "asc".equalsIgnoreCase(sortDir) ? sort.ascending() : sort.descending();

        Pageable pageable = PageRequest.of(page, size, sort);

        Page<PastProjectEntity> pageData = projectRepo
                .findByUser_IdAndIsDeletedFalse(userId, pageable);

        var items = pageData.getContent().stream()
                .map(e -> PastProjectDTO.ProjectListItem.builder()
                        .id(e.getId())
                        .companyName(e.getCompanyName())
                        .projectName(e.getProjectName())
                        .constructionLevel(e.getConstructionLevel())
                        .projectType(e.getProjectType())
                        .startDate(e.getStartDate())
                        .endDate(e.getEndDate())
                        .isDeleted(e.getIsDeleted())
                        .build())
                .collect(Collectors.toList());

        return PaginatedResponse.<PastProjectDTO.ProjectListItem>builder()
                .data(items)
                .currentPage(pageData.getNumber())
                .pageSize(pageData.getSize())
                .totalItems(pageData.getTotalElements())
                .totalPages(pageData.getTotalPages())
                .build();
    }
}
