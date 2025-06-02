package com.chp.chpers.service.impl;

import com.chp.chpers.common.constant.ErrorEnum;
import com.chp.chpers.common.exception.APIException;
import com.chp.chpers.dto.CertificateDTO;
import com.chp.chpers.entity.CertificateEntity;
import com.chp.chpers.entity.UserSkillEntity;
import com.chp.chpers.repository.CertificateRepository;
import com.chp.chpers.repository.UserSkillRepository;
import com.chp.chpers.service.CertificateService;
import com.chp.chpers.util.CommonUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CertificateServiceImpl implements CertificateService {

    private final CertificateRepository certificateRepo;
    private final UserSkillRepository userSkillRepo;

    @Override
    public Integer createCertificate(CertificateDTO.CreateRequest dto) {
        UserSkillEntity us = null;
        if (dto.userSkillId() != null) {
            us = userSkillRepo.findById(dto.userSkillId())
                    .orElseThrow(() -> new APIException(
                            ErrorEnum.RESOURCE_NOT_FOUND,
                            "Không tìm thấy UserSkill ID " + dto.userSkillId()
                    ));
        }

        CertificateEntity cert = CertificateEntity.builder()
                .userSkill(us)
                .certificateType(dto.certificateType())
                .name(dto.name())
                .institution(dto.institution())
                .issueDate(dto.issueDate())
                .expiryDate(dto.expiryDate())
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .updatedBy(CommonUtils.getCurrentUserName())
                .build();

        certificateRepo.save(cert);
        return cert.getId();
    }

    @Override
    public void updateCertificate(Integer id, CertificateDTO.UpdateRequest dto) {
        CertificateEntity cert = certificateRepo.findById(id)
                .orElseThrow(() -> new APIException(
                        ErrorEnum.RESOURCE_NOT_FOUND,
                        "Không tìm thấy Certificate ID " + id
                ));

        if (dto.userSkillId() != null) {
            UserSkillEntity us = userSkillRepo.findById(dto.userSkillId())
                    .orElseThrow(() -> new APIException(
                            ErrorEnum.RESOURCE_NOT_FOUND,
                            "Không tìm thấy UserSkill ID " + dto.userSkillId()
                    ));
            cert.setUserSkill(us);
        } else {
            cert.setUserSkill(null);
        }

        cert.setCertificateType(dto.certificateType());
        cert.setName(dto.name());
        cert.setInstitution(dto.institution());
        cert.setIssueDate(dto.issueDate());
        cert.setExpiryDate(dto.expiryDate());
        cert.setUpdatedAt(LocalDateTime.now());
        cert.setUpdatedBy(CommonUtils.getCurrentUserName());

        certificateRepo.save(cert);
    }

    @Override
    public void deleteCertificate(Integer id) {
        CertificateEntity cert = certificateRepo.findById(id)
                .orElseThrow(() -> new APIException(
                        ErrorEnum.RESOURCE_NOT_FOUND,
                        "Không tìm thấy Certificate ID " + id
                ));
        certificateRepo.delete(cert);
    }

    @Override
    public CertificateDTO.Detail getCertificateDetail(Integer id) {
        CertificateEntity cert = certificateRepo.findById(id)
                .orElseThrow(() -> new APIException(
                        ErrorEnum.RESOURCE_NOT_FOUND,
                        "Không tìm thấy Certificate ID " + id
                ));

        Integer userId = null;
        Integer skillId = null;
        if (cert.getUserSkill() != null) {
            userId = cert.getUserSkill().getUser().getId();
            skillId = cert.getUserSkill().getSkill().getId();
        }

        return new CertificateDTO.Detail(
                cert.getId(),
                cert.getUserSkill() != null ? cert.getUserSkill().getId() : null,
                userId,
                skillId,
                cert.getCertificateType(),
                cert.getName(),
                cert.getInstitution(),
                cert.getIssueDate(),
                cert.getExpiryDate()
        );
    }

    @Override
    public CertificateDTO.ListResponse listCertificatesByUserSkill(Integer userSkillId) {
        // Kiểm tra userSkill tồn tại
        userSkillRepo.findById(userSkillId)
                .orElseThrow(() -> new APIException(
                        ErrorEnum.RESOURCE_NOT_FOUND,
                        "Không tìm thấy UserSkill ID " + userSkillId
                ));

        var list = certificateRepo.findByUserSkill_Id(userSkillId).stream()
                .map(c -> new CertificateDTO.ListItem(
                        c.getId(),
                        c.getCertificateType(),
                        c.getName(),
                        c.getInstitution(),
                        c.getIssueDate(),
                        c.getExpiryDate()
                ))
                .collect(Collectors.toList());
        return new CertificateDTO.ListResponse(list);
    }

    @Override
    public CertificateDTO.ListResponse listCertificatesByUser(Integer userId) {
        var list = certificateRepo.findByUserSkill_User_Id(userId).stream()
                .map(c -> new CertificateDTO.ListItem(
                        c.getId(),
                        c.getCertificateType(),
                        c.getName(),
                        c.getInstitution(),
                        c.getIssueDate(),
                        c.getExpiryDate()
                ))
                .collect(Collectors.toList());
        return new CertificateDTO.ListResponse(list);
    }
}
