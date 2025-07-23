package com.chp.chpers.service.impl;

import com.chp.chpers.common.constant.ErrorEnum;
import com.chp.chpers.common.exception.APIException;
import com.chp.chpers.dto.NotificationDTO;
import com.chp.chpers.entity.NotificationTemplateEntity;
import com.chp.chpers.model.PaginatedResponse;
import com.chp.chpers.repository.NotificationTemplateRepository;
import com.chp.chpers.service.NotificationTemplateService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class NotificationTemplateServiceImpl implements NotificationTemplateService {

    private final NotificationTemplateRepository templateRepository;

    @Override
    @Transactional
    public NotificationDTO.TemplateDetail createTemplate(NotificationDTO.CreateTemplateRequest request) {
        NotificationTemplateEntity newTemplate = NotificationTemplateEntity.builder()
                .eventType(request.eventType())
                .channel(request.channel())
                .titleTemplate(request.titleTemplate())
                .contentTemplate(request.contentTemplate())
                .recipientType(request.recipientType())
                .recipientCriteria(request.recipientCriteria())
                .isActive(request.isActive())
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();
        NotificationTemplateEntity saved = templateRepository.save(newTemplate);
        return mapToDetailDTO(saved);
    }

    @Override
    @Transactional
    public NotificationDTO.TemplateDetail updateTemplate(Integer templateId, NotificationDTO.UpdateTemplateRequest request) {
        NotificationTemplateEntity template = templateRepository.findById(templateId)
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Không tìm thấy mẫu thông báo."));

        template.setChannel(request.channel());
        template.setTitleTemplate(request.titleTemplate());
        template.setContentTemplate(request.contentTemplate());
        template.setRecipientType(request.recipientType());
        template.setRecipientCriteria(request.recipientCriteria());
        template.setIsActive(request.isActive());
        template.setUpdatedAt(LocalDateTime.now());

        NotificationTemplateEntity updated = templateRepository.save(template);
        return mapToDetailDTO(updated);
    }

    @Override
    @Transactional
    public void deleteTemplate(Integer templateId) {
        if (!templateRepository.existsById(templateId)) {
            throw new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Không tìm thấy mẫu thông báo.");
        }
        templateRepository.deleteById(templateId);
    }

    @Override
    public NotificationDTO.TemplateDetail getTemplate(Integer templateId) {
        return templateRepository.findById(templateId)
                .map(this::mapToDetailDTO)
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Không tìm thấy mẫu thông báo."));
    }

    @Override
    public PaginatedResponse<NotificationDTO.TemplateListItem> getAllTemplates(int page, int size, String sortBy, String sortDir) {
        Sort sort = Sort.by(Sort.Direction.fromString(sortDir), sortBy);
        Pageable pageable = PageRequest.of(page, size, sort);
        Page<NotificationTemplateEntity> templatePage = templateRepository.findAll(pageable);

        List<NotificationDTO.TemplateListItem> dtoList = templatePage.getContent().stream()
                .map(this::mapToListItemDTO)
                .collect(Collectors.toList());

        return new PaginatedResponse<>(dtoList, templatePage.getNumber(), templatePage.getSize(), templatePage.getTotalElements(), templatePage.getTotalPages());
    }

    private NotificationDTO.TemplateDetail mapToDetailDTO(NotificationTemplateEntity entity) {
        return NotificationDTO.TemplateDetail.builder()
                .id(entity.getId())
                .eventType(entity.getEventType())
                .channel(entity.getChannel())
                .titleTemplate(entity.getTitleTemplate())
                .contentTemplate(entity.getContentTemplate())
                .recipientType(entity.getRecipientType())
                .recipientCriteria(entity.getRecipientCriteria())
                .isActive(entity.getIsActive())
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .build();
    }

    private NotificationDTO.TemplateListItem mapToListItemDTO(NotificationTemplateEntity entity) {
        return NotificationDTO.TemplateListItem.builder()
                .id(entity.getId())
                .eventType(entity.getEventType())
                .channel(entity.getChannel())
                .titleTemplate(entity.getTitleTemplate())
                .recipientType(entity.getRecipientType())
                .isActive(entity.getIsActive())
                .updatedAt(entity.getUpdatedAt())
                .build();
    }
}