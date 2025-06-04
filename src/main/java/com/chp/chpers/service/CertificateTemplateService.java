package com.chp.chpers.service;

import com.chp.chpers.dto.CertificateTemplateDTO;
import com.chp.chpers.model.PaginatedResponse;

import java.util.List;
import java.util.Set;

public interface CertificateTemplateService {
    CertificateTemplateDTO.TemplateDetail createTemplate(CertificateTemplateDTO.CreateTemplateRequest request);
    CertificateTemplateDTO.TemplateDetail updateTemplate(Integer templateId, CertificateTemplateDTO.UpdateTemplateRequest request);
    void deleteTemplate(Integer templateId); // Soft delete
    CertificateTemplateDTO.TemplateDetail getTemplateDetail(Integer templateId);
    List<CertificateTemplateDTO.TemplateListItem> getAllTemplates(); // For dropdowns, etc.
    PaginatedResponse<CertificateTemplateDTO.TemplateListItem> listTemplates(String searchTerm, int page, int size, String sortBy, String sortDir);

    // Methods for managing skills associated with a template
    void addSkillsToTemplate(Integer templateId, Set<Integer> skillIds);
    void removeSkillFromTemplate(Integer templateId, Integer skillId);
    void setSkillsForTemplate(Integer templateId, Set<Integer> skillIds); // Replaces all skills
}