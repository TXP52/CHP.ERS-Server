package com.chp.chpers.service;

import com.chp.chpers.dto.CertificateTagDTO;
import com.chp.chpers.model.PaginatedResponse; // Đã có sẵn

import java.util.List;

public interface CertificateTagService {
    CertificateTagDTO.TagDetail createTag(CertificateTagDTO.CreateTagRequest request);
    CertificateTagDTO.TagDetail updateTag(Integer tagId, CertificateTagDTO.UpdateTagRequest request);
    void deleteTag(Integer tagId); // Consider soft delete if tags are widely used
    CertificateTagDTO.TagDetail getTagDetail(Integer tagId);
    List<CertificateTagDTO.TagListItem> getAllTags(); // For dropdowns, etc.
    PaginatedResponse<CertificateTagDTO.TagListItem> listTags(String searchTerm, int page, int size, String sortBy, String sortDir);
}