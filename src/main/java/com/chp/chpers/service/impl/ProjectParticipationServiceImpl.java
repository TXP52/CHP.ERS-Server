package com.chp.chpers.service.impl;

import com.chp.chpers.common.constant.ErrorEnum; //
import com.chp.chpers.common.exception.APIException; //
import com.chp.chpers.config.approval.RequiresApproval;
import com.chp.chpers.dto.ProjectParticipationDTO;
import com.chp.chpers.entity.CompanyCategoryEntity;
import com.chp.chpers.entity.ProjectCategoryEntity;
import com.chp.chpers.entity.ProjectParticipationEntity;
import com.chp.chpers.entity.UserEntity;
import com.chp.chpers.model.PaginatedResponse; //
import com.chp.chpers.repository.CompanyCategoryRepository;
import com.chp.chpers.repository.ProjectCategoryRepository;
import com.chp.chpers.repository.ProjectParticipationRepository;
import com.chp.chpers.repository.UserRepository; //
import com.chp.chpers.service.ProjectParticipationService;
import com.chp.chpers.util.CommonUtils; //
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
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ProjectParticipationServiceImpl implements ProjectParticipationService {

    private final ProjectParticipationRepository projectParticipationRepo;
    private final UserRepository userRepo; //
    private final ProjectCategoryRepository projectCategoryRepo;
    private final CompanyCategoryRepository companyCategoryRepo; // Cần cho liên kết tùy chọn

    // Helper method để tạo snapshot
    private ObjectNode toProjectParticipationSnapshot(ProjectParticipationEntity pp) {
        ObjectNode node = CommonUtils.MAPPER.createObjectNode();
        if (pp == null) return node;

        node.put("userId", pp.getUser() != null ? pp.getUser().getId() : null);
        node.put("projectCategoryId", pp.getProjectCategory() != null ? pp.getProjectCategory().getId() : null);
        if (pp.getWorkedForCompanyCategory() != null) {
            node.put("workedForCompanyCategoryId", pp.getWorkedForCompanyCategory().getId());
        }
        node.put("projectNameSnapshot", pp.getProjectNameSnapshot());
        node.put("projectRole", pp.getProjectRole());
        node.put("responsibilities", pp.getResponsibilities());
        if (pp.getStartDate() != null) {
            node.put("startDate", pp.getStartDate().toString());
        }
        if (pp.getEndDate() != null) {
            node.put("endDate", pp.getEndDate().toString());
        }
        node.put("teamSize", pp.getTeamSize());
        node.put("technologiesUsed", pp.getTechnologiesUsed());
        node.put("achievements", pp.getAchievements());
        node.put("version", pp.getVersion());
        node.put("updatedAt", LocalDateTime.now().toString());
        node.put("updatedBy", CommonUtils.getCurrentUserName()); //
        return node;
    }


    @Override
    @Transactional
    @RequiresApproval(
            resourceCode = "PROJECT_PARTICIPATION",
            descriptionTemplate = "Yêu cầu tạo kinh nghiệm dự ná cho người dùng",
            targetMethodName = "addProjectParticipation")
    public Integer addProjectParticipation(ProjectParticipationDTO.CreateProjectParticipationRequest request) {
        UserEntity user = userRepo.findById(request.userId())
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "User ID không tìm thấy: " + request.userId())); //

        ProjectCategoryEntity projectCategory = projectCategoryRepo.findById(request.projectCategoryId())
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "ProjectCategory ID không tìm thấy: " + request.projectCategoryId())); //

        CompanyCategoryEntity workedForCompany = null;
        if (request.workedForCompanyCategoryId() != null) {
            workedForCompany = companyCategoryRepo.findById(request.workedForCompanyCategoryId())
                    .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "WorkedForCompanyCategory ID không tìm thấy: " + request.workedForCompanyCategoryId())); //
        }

        ProjectParticipationEntity participation = ProjectParticipationEntity.builder()
                .user(user)
                .projectCategory(projectCategory)
                .workedForCompanyCategory(workedForCompany) // Có thể null
                .projectNameSnapshot(request.projectNameSnapshot() != null ? request.projectNameSnapshot() : projectCategory.getProjectName())
                .projectRole(request.projectRole())
                .responsibilities(request.responsibilities())
                .startDate(request.startDate())
                .endDate(request.endDate())
                .teamSize(request.teamSize())
                .technologiesUsed(request.technologiesUsed())
                .achievements(request.achievements())
                .createdAt(LocalDateTime.now())
                .createdBy(CommonUtils.getCurrentUserName()) //
                .updatedAt(LocalDateTime.now())
                .updatedBy(CommonUtils.getCurrentUserName()) //
                .isDeleted(false)
                .version(1)
                .history(CommonUtils.MAPPER.createArrayNode()) //
                .build();

        ProjectParticipationEntity savedEntity = projectParticipationRepo.save(participation);
        return savedEntity.getId();
    }

    @Override
    @Transactional
    @RequiresApproval(
            resourceCode = "PROJECT_PARTICIPATION",
            descriptionTemplate = "Yêu cầu cập nhật kinh nghiệm dự ná cho người dùng",
            targetMethodName = "updateProjectParticipation")
    public void updateProjectParticipation(Integer ppId, ProjectParticipationDTO.UpdateProjectParticipationRequest request) {
        ProjectParticipationEntity participation = projectParticipationRepo.findById(ppId)
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "ProjectParticipation ID không tìm thấy: " + ppId)); //

        ProjectCategoryEntity projectCategory = projectCategoryRepo.findById(request.projectCategoryId())
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "ProjectCategory ID không tìm thấy: " + request.projectCategoryId())); //

        CompanyCategoryEntity workedForCompany = null;
        if (request.workedForCompanyCategoryId() != null) {
            workedForCompany = companyCategoryRepo.findById(request.workedForCompanyCategoryId())
                    .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "WorkedForCompanyCategory ID không tìm thấy: " + request.workedForCompanyCategoryId())); //
        }

        // 1. Snapshot
        ObjectNode snapshot = toProjectParticipationSnapshot(participation);
        ArrayNode newHistory = CommonUtils.appendHistory(participation.getHistory(), snapshot); //
        participation.setHistory(newHistory);

        // 2. Update fields
        participation.setProjectCategory(projectCategory);
        participation.setWorkedForCompanyCategory(workedForCompany);
        participation.setProjectNameSnapshot(request.projectNameSnapshot() != null ? request.projectNameSnapshot() : projectCategory.getProjectName());
        participation.setProjectRole(request.projectRole());
        participation.setResponsibilities(request.responsibilities());
        participation.setStartDate(request.startDate());
        participation.setEndDate(request.endDate());
        participation.setTeamSize(request.teamSize());
        participation.setTechnologiesUsed(request.technologiesUsed());
        participation.setAchievements(request.achievements());
        participation.setUpdatedAt(LocalDateTime.now());
        participation.setUpdatedBy(CommonUtils.getCurrentUserName()); //

        projectParticipationRepo.save(participation);
    }

    @Override
    @Transactional
    public void deleteProjectParticipation(Integer projectParticipationId) {
        ProjectParticipationEntity participation = projectParticipationRepo.findById(projectParticipationId)
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "ProjectParticipation ID không tìm thấy: " + projectParticipationId)); //

        ObjectNode snapshot = toProjectParticipationSnapshot(participation);
        ArrayNode newHistory = CommonUtils.appendHistory(participation.getHistory(), snapshot); //
        participation.setHistory(newHistory);

        participation.setIsDeleted(true);
        participation.setUpdatedAt(LocalDateTime.now());
        participation.setUpdatedBy(CommonUtils.getCurrentUserName()); //

        projectParticipationRepo.save(participation);
    }

    @Override
    public ProjectParticipationDTO.ProjectParticipationDetail getProjectParticipationDetail(Integer ppId) {
        ProjectParticipationEntity pp = projectParticipationRepo.findById(ppId)
                .filter(entity -> !Boolean.TRUE.equals(entity.getIsDeleted()))
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "ProjectParticipation ID không tìm thấy: " + ppId)); //

        UserEntity user = pp.getUser();
        ProjectCategoryEntity pc = pp.getProjectCategory();
        CompanyCategoryEntity wfc = pp.getWorkedForCompanyCategory();

        return ProjectParticipationDTO.ProjectParticipationDetail.builder()
                .id(pp.getId())
                .userId(user != null ? user.getId() : null)
                .userName(user != null ? user.getUsername() : null)
                .projectCategoryId(pc != null ? pc.getId() : null)
                .projectCategoryName(pc != null ? pc.getProjectName() : null)
                .workedForCompanyCategoryId(wfc != null ? wfc.getId() : null)
                .workedForCompanyCategoryName(wfc != null ? wfc.getCompanyName() : null)
                .projectNameSnapshot(pp.getProjectNameSnapshot())
                .projectRole(pp.getProjectRole())
                .responsibilities(pp.getResponsibilities())
                .startDate(pp.getStartDate())
                .endDate(pp.getEndDate())
                .teamSize(pp.getTeamSize())
                .technologiesUsed(pp.getTechnologiesUsed())
                .achievements(pp.getAchievements())
                .createdAt(pp.getCreatedAt())
                .createdBy(pp.getCreatedBy())
                .updatedAt(pp.getUpdatedAt())
                .updatedBy(pp.getUpdatedBy())
                .version(pp.getVersion())
                .build();
    }

    @Override
    public PaginatedResponse<ProjectParticipationDTO.ProjectParticipationListItem> listProjectParticipationsByUser(
            Integer userId, int page, int size, String sortBy, String sortDir) {

        userRepo.findById(userId)
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "User ID không tìm thấy: " + userId)); //

        Sort sort = Sort.by(sortBy == null || sortBy.isBlank() ? "startDate" : sortBy);
        sort = "desc".equalsIgnoreCase(sortDir) ? sort.descending() : sort.ascending();

        Pageable pageable = PageRequest.of(page, size, sort); //
        Page<ProjectParticipationEntity> pageData = projectParticipationRepo.findByUser_IdAndIsDeletedFalse(userId, pageable);

        var items = pageData.getContent().stream()
                .map(pp -> ProjectParticipationDTO.ProjectParticipationListItem.builder()
                        .id(pp.getId())
                        .projectNameSnapshot(pp.getProjectNameSnapshot())
                        .projectRole(pp.getProjectRole())
                        .startDate(pp.getStartDate())
                        .endDate(pp.getEndDate())
                        .technologiesUsed(pp.getTechnologiesUsed())
                        .build())
                .collect(Collectors.toList());

        return PaginatedResponse.<ProjectParticipationDTO.ProjectParticipationListItem>builder() //
                .data(items)
                .currentPage(pageData.getNumber())
                .pageSize(pageData.getSize())
                .totalItems(pageData.getTotalElements())
                .totalPages(pageData.getTotalPages())
                .build();
    }
}