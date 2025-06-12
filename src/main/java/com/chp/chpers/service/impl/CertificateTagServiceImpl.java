package com.chp.chpers.service.impl;

import com.chp.chpers.common.constant.ErrorEnum;
import com.chp.chpers.common.exception.APIException;
import com.chp.chpers.dto.CertificateTagDTO;
import com.chp.chpers.entity.CertificateTagEntity;
import com.chp.chpers.model.PaginatedResponse;
import com.chp.chpers.repository.CertificateTagRepository;
import com.chp.chpers.service.CertificateTagService;
import com.chp.chpers.util.CommonUtils;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CertificateTagServiceImpl implements CertificateTagService {

    private final CertificateTagRepository tagRepository;

    @Override
    @Transactional
    public CertificateTagDTO.TagDetail createTag(CertificateTagDTO.CreateTagRequest request) {
        tagRepository.findByNameIgnoreCase(request.name()).ifPresent(existingTag -> {
            throw new APIException(ErrorEnum.DUPLICATE_ENTRY, "Tag với tên '" + request.name() + "' đã tồn tại.");
        });

        CertificateTagEntity newTag = CertificateTagEntity.builder()
                .name(request.name())
                .description(request.description())
                .createdAt(LocalDateTime.now())
                .createdBy(CommonUtils.getCurrentUserName())
                .updatedAt(LocalDateTime.now())
                .updatedBy(CommonUtils.getCurrentUserName())
                .build();

        CertificateTagEntity savedTag = tagRepository.save(newTag);
        return mapToDetailDTO(savedTag);
    }

    @Override
    @Transactional
    public CertificateTagDTO.TagDetail updateTag(Integer tagId, CertificateTagDTO.UpdateTagRequest request) {
        CertificateTagEntity tag = tagRepository.findById(tagId)
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Tag ID không tìm thấy: " + tagId));

        // Check for duplicate name if name is changed
        if (!tag.getName().equalsIgnoreCase(request.name())) {
            tagRepository.findByNameIgnoreCase(request.name()).ifPresent(existingTag -> {
                if (!existingTag.getId().equals(tagId)) {
                    throw new APIException(ErrorEnum.DUPLICATE_ENTRY, "Tag với tên '" + request.name() + "' đã tồn tại.");
                }
            });
        }

        tag.setName(request.name());
        tag.setDescription(request.description());
        tag.setUpdatedAt(LocalDateTime.now());
        tag.setUpdatedBy(CommonUtils.getCurrentUserName());

        CertificateTagEntity updatedTag = tagRepository.save(tag);
        return mapToDetailDTO(updatedTag);
    }

    @Override
    @Transactional
    public void deleteTag(Integer tagId) {
        CertificateTagEntity tag = tagRepository.findById(tagId)
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Tag ID không tìm thấy: " + tagId));

        // Consider checking if the tag is in use before deleting, or use soft delete.
        // For now, direct delete.
        if (!tag.getCertificates().isEmpty()) {
            throw new APIException(ErrorEnum.OPERATION_NOT_ALLOWED, "Tag đang được sử dụng bởi chứng chỉ, không thể xóa.");
        }
        tagRepository.delete(tag);
    }

    @Override
    public CertificateTagDTO.TagDetail getTagDetail(Integer tagId) {
        CertificateTagEntity tag = tagRepository.findById(tagId)
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Tag ID không tìm thấy: " + tagId));
        return mapToDetailDTO(tag);
    }

    @Override
    public List<CertificateTagDTO.TagListItem> getAllTags() {
        return tagRepository.findAll(Sort.by("name")).stream()
                .map(this::mapToListDTO)
                .collect(Collectors.toList());
    }

    @Override
    public PaginatedResponse<CertificateTagDTO.TagListItem> listTags(String searchTerm, int page, int size, String sortBy, String sortDir) {
        Sort sort = Sort.by(sortBy == null || sortBy.isBlank() ? "name" : sortBy);
        sort = "desc".equalsIgnoreCase(sortDir) ? sort.descending() : sort.ascending();
        Pageable pageable = PageRequest.of(page, size, sort);

        Specification<CertificateTagEntity> spec = (root, query, cb) -> {
            if (StringUtils.hasText(searchTerm)) {
                String pattern = "%" + searchTerm.toLowerCase() + "%";
                return cb.or(
                        cb.like(cb.lower(root.get("name")), pattern),
                        cb.like(cb.lower(root.get("description")), pattern)
                );
            }
            return cb.conjunction();
        };

        Page<CertificateTagEntity> pageData = tagRepository.findAll(spec, pageable);

        List<CertificateTagDTO.TagListItem> listItems = pageData.getContent().stream()
                .map(this::mapToListDTO)
                .collect(Collectors.toList());

        return PaginatedResponse.<CertificateTagDTO.TagListItem>builder()
                .data(listItems)
                .currentPage(pageData.getNumber())
                .pageSize(pageData.getSize())
                .totalItems(pageData.getTotalElements())
                .totalPages(pageData.getTotalPages())
                .build();
    }

    private CertificateTagDTO.TagDetail mapToDetailDTO(CertificateTagEntity tag) {
        return CertificateTagDTO.TagDetail.builder()
                .id(tag.getId())
                .name(tag.getName())
                .description(tag.getDescription())
                .createdAt(tag.getCreatedAt())
                .createdBy(tag.getCreatedBy())
                .updatedAt(tag.getUpdatedAt())
                .updatedBy(tag.getUpdatedBy())
                .build();
    }

    private CertificateTagDTO.TagListItem mapToListDTO(CertificateTagEntity tag) {
        return CertificateTagDTO.TagListItem.builder()
                .id(tag.getId())
                .name(tag.getName())
                .description(tag.getDescription())
                .build();
    }
}