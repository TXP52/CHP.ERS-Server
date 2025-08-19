package com.chp.chpers.service.impl;

import com.chp.chpers.common.constant.ErrorEnum;
import com.chp.chpers.common.exception.APIException;
import com.chp.chpers.dto.CompanyCategoryDTO;
import com.chp.chpers.entity.CompanyCategoryEntity;
import com.chp.chpers.model.PaginatedResponse;
import com.chp.chpers.repository.CompanyCategoryRepository;
import com.chp.chpers.repository.ProjectParticipationRepository;
import com.chp.chpers.repository.WorkExperienceRepository;
import com.chp.chpers.service.CompanyCategoryService;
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
public class CompanyCategoryServiceImpl implements CompanyCategoryService {

    private final CompanyCategoryRepository companyCategoryRepo;
    private final WorkExperienceRepository workExperienceRepo;
    private final ProjectParticipationRepository projectParticipationRepo;

    private ObjectNode toCompanyCategorySnapshot(CompanyCategoryEntity cc) {
        ObjectNode node = CommonUtils.MAPPER.createObjectNode();
        if (cc == null) return node;
        node.put("companyName", cc.getCompanyName());
        node.put("contactPerson", cc.getContactPerson());
        node.put("contactEmail", cc.getContactEmail());
        node.put("contactPhone", cc.getContactPhone());
        if (cc.getStartDate() != null) node.put("startDate", cc.getStartDate().toString());
        if (cc.getEndDate() != null) node.put("endDate", cc.getEndDate().toString());
        node.put("updatedAt", LocalDateTime.now().toString());
        node.put("updatedBy", CommonUtils.getCurrentUserName());
        node.put("version", cc.getVersion());
        return node;
    }

    @Override
    @Transactional
    public Integer createCompanyCategory(CompanyCategoryDTO.CreateCompanyCategoryRequest request) {
        companyCategoryRepo.findByCompanyNameIgnoreCaseAndIsDeletedFalse(request.companyName()).ifPresent(existing -> {
            throw new APIException(ErrorEnum.DUPLICATE_ENTRY, "Tên công ty '" + request.companyName() + "' đã tồn tại.");
        });

        CompanyCategoryEntity category = CompanyCategoryEntity.builder()
                .companyName(request.companyName())
                .contactPerson(request.contactPerson())
                .contactEmail(request.contactEmail())
                .contactPhone(request.contactPhone())
                .startDate(request.startDate())
                .endDate(request.endDate())
                .createdAt(LocalDateTime.now())
                .createdBy(CommonUtils.getCurrentUserName())
                .updatedAt(LocalDateTime.now())
                .updatedBy(CommonUtils.getCurrentUserName())
                .isDeleted(false)
                .version(1)
                .history(CommonUtils.MAPPER.createArrayNode())
                .build();
        CompanyCategoryEntity saved = companyCategoryRepo.save(category);
        return saved.getId();
    }

    @Override
    @Transactional
    public void updateCompanyCategory(Integer categoryId, CompanyCategoryDTO.UpdateCompanyCategoryRequest request) {
        CompanyCategoryEntity category = companyCategoryRepo.findById(categoryId)
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "CompanyCategory ID không tìm thấy: " + categoryId));

        if (!category.getCompanyName().equalsIgnoreCase(request.companyName())) {
            companyCategoryRepo.findByCompanyNameIgnoreCaseAndIsDeletedFalse(request.companyName()).ifPresent(existing -> {
                if (!existing.getId().equals(categoryId)) {
                    throw new APIException(ErrorEnum.DUPLICATE_ENTRY, "Tên công ty '" + request.companyName() + "' đã tồn tại.");
                }
            });
        }

        ObjectNode snapshot = toCompanyCategorySnapshot(category);
        ArrayNode newHistory = CommonUtils.appendHistory(category.getHistory(), snapshot);
        category.setHistory(newHistory);

        category.setCompanyName(request.companyName());
        category.setContactPerson(request.contactPerson());
        category.setContactEmail(request.contactEmail());
        category.setContactPhone(request.contactPhone());
        category.setStartDate(request.startDate());
        category.setEndDate(request.endDate());
        category.setUpdatedAt(LocalDateTime.now());
        category.setUpdatedBy(CommonUtils.getCurrentUserName());

        companyCategoryRepo.save(category);
    }

    @Override
    @Transactional
    public void deleteCompanyCategory(Integer categoryId) {
        CompanyCategoryEntity category = companyCategoryRepo.findById(categoryId)
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "CompanyCategory ID không tìm thấy: " + categoryId));

        boolean isInUseInWorkExperience = workExperienceRepo.existsByCompanyCategory_IdAndIsDeletedFalse(categoryId);
        if (isInUseInWorkExperience) {
            throw new APIException(ErrorEnum.OPERATION_NOT_ALLOWED, "Không thể xóa. Danh mục công ty đang được sử dụng trong Kinh nghiệm làm việc.");
        }

        boolean isInUseInProjectParticipation = projectParticipationRepo.existsByWorkedForCompanyCategory_IdAndIsDeletedFalse(categoryId);
        if (isInUseInProjectParticipation) {
            throw new APIException(ErrorEnum.OPERATION_NOT_ALLOWED, "Không thể xóa. Danh mục công ty đang được sử dụng trong Kinh nghiệm dự án.");
        }

        ObjectNode snapshot = toCompanyCategorySnapshot(category);
        ArrayNode newHistory = CommonUtils.appendHistory(category.getHistory(), snapshot);
        category.setHistory(newHistory);

        category.setIsDeleted(true);
        category.setUpdatedAt(LocalDateTime.now());
        category.setUpdatedBy(CommonUtils.getCurrentUserName());
        companyCategoryRepo.save(category);
    }

    @Override
    public CompanyCategoryDTO.CompanyCategoryDetail getCompanyCategoryDetail(Integer categoryId) {
        CompanyCategoryEntity cc = companyCategoryRepo.findById(categoryId)
                .filter(c -> !Boolean.TRUE.equals(c.getIsDeleted()))
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "CompanyCategory ID không tìm thấy: " + categoryId));

        return CompanyCategoryDTO.CompanyCategoryDetail.builder()
                .id(cc.getId())
                .companyName(cc.getCompanyName())
                .contactPerson(cc.getContactPerson())
                .contactEmail(cc.getContactEmail())
                .contactPhone(cc.getContactPhone())
                .startDate(cc.getStartDate())
                .endDate(cc.getEndDate())
                .createdAt(cc.getCreatedAt())
                .createdBy(cc.getCreatedBy())
                .updatedAt(cc.getUpdatedAt())
                .updatedBy(cc.getUpdatedBy())
                .version(cc.getVersion())
                .build();
    }

    @Override
    public List<CompanyCategoryDTO.CompanyCategoryListItem> listAllCompanyCategories() {
        return companyCategoryRepo.findByIsDeletedFalse().stream()
                .map(cc -> CompanyCategoryDTO.CompanyCategoryListItem.builder()
                        .id(cc.getId())
                        .companyName(cc.getCompanyName())
                        .contactPerson(cc.getContactPerson())
                        .contactPhone(cc.getContactPhone())
                        .build())
                .collect(Collectors.toList());
    }

    @Override
    public PaginatedResponse<CompanyCategoryDTO.CompanyCategoryListItem> listCompanyCategories(
            String search, int page, int size, String sortBy, String sortDir) {

        Sort sort = Sort.by(sortBy == null || sortBy.isBlank() ? "companyName" : sortBy);
        sort = "asc".equalsIgnoreCase(sortDir) ? sort.ascending() : sort.descending();
        Pageable pageable = PageRequest.of(page, size, sort);

        Page<CompanyCategoryEntity> pageData = companyCategoryRepo.findByIsDeletedFalseAndCompanyNameContainingIgnoreCase(
                search == null ? "" : search, pageable
        );

        var items = pageData.getContent().stream()
                .map(cc -> CompanyCategoryDTO.CompanyCategoryListItem.builder()
                        .id(cc.getId())
                        .companyName(cc.getCompanyName())
                        .contactPerson(cc.getContactPerson())
                        .contactPhone(cc.getContactPhone())
                        .build())
                .collect(Collectors.toList());

        return PaginatedResponse.<CompanyCategoryDTO.CompanyCategoryListItem>builder()
                .data(items)
                .currentPage(pageData.getNumber())
                .pageSize(pageData.getSize())
                .totalItems(pageData.getTotalElements())
                .totalPages(pageData.getTotalPages())
                .build();
    }
}