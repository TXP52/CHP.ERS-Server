package com.chp.chpers.service;

import com.chp.chpers.dto.CertificateDTO;
import com.chp.chpers.model.PaginatedResponse;

public interface CertificateService {
    Integer createCertificate(CertificateDTO.CreateRequest dto);
    void updateCertificate(Integer id, CertificateDTO.UpdateRequest dto);
    void deleteCertificate(Integer id);
    CertificateDTO.Detail getCertificateDetail(Integer id);

    // List theo userSkillId (phân trang/sort)
    PaginatedResponse<CertificateDTO.ListItem> listCertificatesByUserSkill(
            Integer userSkillId,
            String sortBy,
            String sortDir,
            int page,
            int size
    );

    // List theo userId (bất kể userSkill) (phân trang/sort)
    PaginatedResponse<CertificateDTO.ListItem> listCertificatesByUser(
            Integer userId,
            String sortBy,
            String sortDir,
            int page,
            int size
    );
}
