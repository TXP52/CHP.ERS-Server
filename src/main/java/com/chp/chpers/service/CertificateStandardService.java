package com.chp.chpers.service;

import com.chp.chpers.dto.CertificateStandardDTO;
import com.chp.chpers.model.PaginatedResponse;

import java.util.List;
import java.util.Set;

public interface CertificateStandardService {
    CertificateStandardDTO.StandardDetail createStandard(CertificateStandardDTO.CreateStandardRequest request);
    CertificateStandardDTO.StandardDetail updateStandard(Integer standardId, CertificateStandardDTO.UpdateStandardRequest request);
    void deleteStandard(Integer standardId);
    CertificateStandardDTO.StandardDetail getStandardDetail(Integer standardId);
    List<CertificateStandardDTO.StandardListItem> getAllStandards();
    PaginatedResponse<CertificateStandardDTO.StandardListItem> listStandards(String searchTerm, int page, int size, String sortBy, String sortDir);
    void addSkillsToStandard(Integer standardId, Set<Integer> skillIds);
    void removeSkillFromStandard(Integer standardId, Integer skillId);
    void setSkillsForStandard(Integer standardId, Set<Integer> skillIds);
}