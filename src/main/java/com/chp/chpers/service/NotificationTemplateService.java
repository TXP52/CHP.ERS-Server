package com.chp.chpers.service;

import com.chp.chpers.dto.NotificationDTO;
import com.chp.chpers.model.PaginatedResponse;

public interface NotificationTemplateService {
    NotificationDTO.TemplateDetail createTemplate(NotificationDTO.CreateTemplateRequest request);
    NotificationDTO.TemplateDetail updateTemplate(Integer templateId, NotificationDTO.UpdateTemplateRequest request);
    void deleteTemplate(Integer templateId);
    NotificationDTO.TemplateDetail getTemplate(Integer templateId);
    PaginatedResponse<NotificationDTO.TemplateListItem> getAllTemplates(int page, int size, String sortBy, String sortDir);
}