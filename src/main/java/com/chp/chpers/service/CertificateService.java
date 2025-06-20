package com.chp.chpers.service;

import com.chp.chpers.dto.CertificateDTO;
import com.chp.chpers.model.PaginatedResponse;
import org.springframework.web.multipart.MultipartFile;

public interface CertificateService {
    Integer createCertificate(CertificateDTO.CreateCertificateRequest dto, MultipartFile file);
    void updateCertificate(Integer id, CertificateDTO.UpdateCertificateRequest dto, MultipartFile file);
    void deleteCertificate(Integer id);
    CertificateDTO.CertificateDetail getCertificateDetail(Integer id);

    PaginatedResponse<CertificateDTO.CertificateListItem> listCertificatesByUserSkill(
            Integer userSkillId,
            String sortBy,
            String sortDir,
            int page,
            int size
    );

    PaginatedResponse<CertificateDTO.CertificateListItem> listCertificatesByUser(
            Integer userId,
            String sortBy,
            String sortDir,
            int page,
            int size
    );

    PaginatedResponse<CertificateDTO.CertificateListItem> listCertificatesByUser(
            Integer userId,
            String searchTerm,
            String sortBy,
            String sortDir,
            int page,
            int size
    );
}