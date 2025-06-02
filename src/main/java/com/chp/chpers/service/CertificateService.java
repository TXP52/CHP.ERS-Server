package com.chp.chpers.service;

import com.chp.chpers.dto.CertificateDTO;
import com.chp.chpers.model.PaginatedResponse;

public interface CertificateService {
    Integer createCertificate(CertificateDTO.CreateCertificateRequest dto);
    void updateCertificate(Integer id, CertificateDTO.UpdateCertificateRequest dto);
    void deleteCertificate(Integer id);
    CertificateDTO.CertificateDetail getCertificateDetail(Integer id);

    // List theo userSkillId (phân trang/sort)
    PaginatedResponse<CertificateDTO.CertificateListItem> listCertificatesByUserSkill(
            Integer userSkillId,
            String sortBy,
            String sortDir,
            int page,
            int size
    );

    // List theo userId (bất kể userSkill) (phân trang/sort)
    PaginatedResponse<CertificateDTO.CertificateListItem> listCertificatesByUser(
            Integer userId,
            String sortBy,
            String sortDir,
            int page,
            int size
    );
}
