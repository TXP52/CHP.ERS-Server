package com.chp.chpers.service.impl;

import com.chp.chpers.common.constant.ErrorEnum;
import com.chp.chpers.common.exception.APIException;
import com.chp.chpers.dto.CertificateDTO;
import com.chp.chpers.entity.CertificateEntity;
import com.chp.chpers.entity.UserSkillEntity;
import com.chp.chpers.model.PaginatedResponse;
import com.chp.chpers.repository.CertificateRepository;
import com.chp.chpers.repository.UserSkillRepository;
import com.chp.chpers.service.CertificateService;
import com.chp.chpers.util.CommonUtils;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CertificateServiceImpl implements CertificateService {

    private final CertificateRepository certificateRepo;
    private final UserSkillRepository userSkillRepo;

    @Override
    @Transactional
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
                .createdBy(CommonUtils.getCurrentUserName())
                .updatedAt(LocalDateTime.now())
                .updatedBy(CommonUtils.getCurrentUserName())
                .isDeleted(false)
                .version(1)
                .history(CommonUtils.MAPPER.createArrayNode())
                .build();

        certificateRepo.save(cert);
        return cert.getId();
    }

    @Override
    @Transactional
    public void updateCertificate(Integer id, CertificateDTO.UpdateRequest dto) {
        CertificateEntity cert = certificateRepo.findById(id)
                .orElseThrow(() -> new APIException(
                        ErrorEnum.RESOURCE_NOT_FOUND,
                        "Không tìm thấy Certificate ID " + id
                ));

        // 1. Snapshot cũ
        ObjectNode snap = CommonUtils.MAPPER.createObjectNode();
        snap.put("certificateType", cert.getCertificateType().name());
        snap.put("name", cert.getName());
        snap.put("institution", cert.getInstitution());
        snap.put("issueDate", cert.getIssueDate() != null ? cert.getIssueDate().toString() : null);
        snap.put("expiryDate", cert.getExpiryDate() != null ? cert.getExpiryDate().toString() : null);
        snap.put("updatedAt", cert.getUpdatedAt() != null ? cert.getUpdatedAt().toString() : null);
        snap.put("updatedBy", cert.getUpdatedBy());
        snap.put("version", cert.getVersion());
        ArrayNode newHistory = CommonUtils.appendHistory(cert.getHistory(), snap);
        cert.setHistory(newHistory);

        // 2. Cập nhật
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
    @Transactional
    public void deleteCertificate(Integer id) {
        CertificateEntity cert = certificateRepo.findById(id)
                .orElseThrow(() -> new APIException(
                        ErrorEnum.RESOURCE_NOT_FOUND,
                        "Không tìm thấy Certificate ID " + id
                ));
        cert.setIsDeleted(true);
        cert.setUpdatedAt(LocalDateTime.now());
        cert.setUpdatedBy(CommonUtils.getCurrentUserName());
        certificateRepo.save(cert);
    }

    @Override
    @Transactional
    public CertificateDTO.Detail getCertificateDetail(Integer id) {
        CertificateEntity cert = certificateRepo.findById(id)
                .orElseThrow(() -> new APIException(
                        ErrorEnum.RESOURCE_NOT_FOUND,
                        "Không tìm thấy Certificate ID " + id
                ));

        Integer userId = null, skillId = null;
        if (cert.getUserSkill() != null) {
            userId = cert.getUserSkill().getUser().getId();
            skillId = cert.getUserSkill().getSkill().getId();
        }

        return CertificateDTO.Detail.builder()
                .id(cert.getId())
                .userSkillId(cert.getUserSkill() != null ? cert.getUserSkill().getId() : null)
                .userId(userId)
                .skillId(skillId)
                .certificateType(cert.getCertificateType())
                .name(cert.getName())
                .institution(cert.getInstitution())
                .issueDate(cert.getIssueDate())
                .expiryDate(cert.getExpiryDate())
                .createdAt(cert.getCreatedAt())
                .createdBy(cert.getCreatedBy())
                .updatedAt(cert.getUpdatedAt())
                .updatedBy(cert.getUpdatedBy())
                .isDeleted(cert.getIsDeleted())
                .version(cert.getVersion())
                .history(cert.getHistory())
                .build();
    }

    @Override
    @Transactional
    public PaginatedResponse<CertificateDTO.ListItem> listCertificatesByUserSkill(
            Integer userSkillId, String sortBy, String sortDir, int page, int size) {

        // 1. Kiểm tra tồn tại userSkill
        userSkillRepo.findById(userSkillId)
                .orElseThrow(() -> new APIException(
                        ErrorEnum.RESOURCE_NOT_FOUND,
                        "Không tìm thấy UserSkill ID " + userSkillId
                ));

        // 2. Sort
        Sort sort = Sort.by(sortBy == null || sortBy.isBlank() ? "issueDate" : sortBy);
        sort = "asc".equalsIgnoreCase(sortDir) ? sort.ascending() : sort.descending();

        // 3. Pageable
        Pageable pageable = PageRequest.of(page, size, sort);

        // 4. Query
        Page<CertificateEntity> pageData = certificateRepo
                .findByUserSkill_IdAndIsDeletedFalse(userSkillId, pageable);

        // 5. Map sang ListItem
        var items = pageData.getContent().stream()
                .map(c -> CertificateDTO.ListItem.builder()
                        .id(c.getId())
                        .certificateType(c.getCertificateType())
                        .name(c.getName())
                        .institution(c.getInstitution())
                        .issueDate(c.getIssueDate())
                        .expiryDate(c.getExpiryDate())
                        .isDeleted(c.getIsDeleted())
                        .build())
                .collect(Collectors.toList());

        // 6. Trả về PaginatedResponse
        return PaginatedResponse.<CertificateDTO.ListItem>builder()
                .data(items)
                .currentPage(pageData.getNumber())
                .pageSize(pageData.getSize())
                .totalItems(pageData.getTotalElements())
                .totalPages(pageData.getTotalPages())
                .build();
    }

    @Override
    public PaginatedResponse<CertificateDTO.ListItem> listCertificatesByUser(
            Integer userId, String sortBy, String sortDir, int page, int size) {

        // 1. Query trực tiếp: userSkill.User.Id = userId
        Sort sort = Sort.by(sortBy == null || sortBy.isBlank() ? "issueDate" : sortBy);
        sort = "asc".equalsIgnoreCase(sortDir) ? sort.ascending() : sort.descending();
        Pageable pageable = PageRequest.of(page, size, sort);

        Page<CertificateEntity> pageData = certificateRepo
                .findByUserSkill_User_IdAndIsDeletedFalse(userId, pageable);

        var items = pageData.getContent().stream()
                .map(c -> CertificateDTO.ListItem.builder()
                        .id(c.getId())
                        .certificateType(c.getCertificateType())
                        .name(c.getName())
                        .institution(c.getInstitution())
                        .issueDate(c.getIssueDate())
                        .expiryDate(c.getExpiryDate())
                        .isDeleted(c.getIsDeleted())
                        .build())
                .collect(Collectors.toList());

        return PaginatedResponse.<CertificateDTO.ListItem>builder()
                .data(items)
                .currentPage(pageData.getNumber())
                .pageSize(pageData.getSize())
                .totalItems(pageData.getTotalElements())
                .totalPages(pageData.getTotalPages())
                .build();
    }
}
