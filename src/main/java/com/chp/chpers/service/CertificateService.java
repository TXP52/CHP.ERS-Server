package com.chp.chpers.service;

import com.chp.chpers.dto.CertificateDTO;
import com.fasterxml.jackson.databind.JsonNode;

import java.util.List;

public interface CertificateService {
    Integer createCertificate(CertificateDTO.CreateRequest dto);
    void updateCertificate(Integer id, CertificateDTO.UpdateRequest dto);
    void deleteCertificate(Integer id);
    CertificateDTO.Detail getCertificateDetail(Integer id);
    CertificateDTO.ListResponse listCertificatesByUserSkill(Integer userSkillId);
    CertificateDTO.ListResponse listCertificatesByUser(Integer userId);
}
