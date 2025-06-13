package com.chp.chpers.service.impl;

import com.chp.chpers.common.constant.ErrorEnum;
import com.chp.chpers.common.exception.APIException;
import com.chp.chpers.dto.CertificateDTO;
import com.chp.chpers.dto.CertificateTagDTO;
import com.chp.chpers.dto.UserSkillDTO;
import com.chp.chpers.entity.*;
import com.chp.chpers.model.PaginatedResponse;
import com.chp.chpers.repository.*;
import com.chp.chpers.service.AsyncFileService;
import com.chp.chpers.service.CertificateService;
import com.chp.chpers.util.CommonUtils;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CertificateServiceImpl implements CertificateService {

    private final CertificateRepository certificateRepo;
    private final UserRepository userRepo;
    private final CertificateStandardRepository standardRepo;
    private final CertificateTagRepository tagRepo;
    private final UserSkillRepository userSkillRepo;
    private final UserCertificateValidatesUserSkillRepository userCertValidatesSkillRepo;
    private final AsyncFileService asyncFileService;


    @Override
    @Transactional
    public Integer createCertificate(CertificateDTO.CreateCertificateRequest dto, MultipartFile file) {
        UserEntity user = userRepo.findById(dto.userId())
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "User ID không tìm thấy: " + dto.userId()));

        CertificateStandardEntity standard = null;
        if (dto.standardId() != null) {
            standard = standardRepo.findById(dto.standardId())
                    .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Certificate Standard ID không tìm thấy: " + dto.standardId()));
        }

        CertificateEntity cert = CertificateEntity.builder()
                .user(user)
                .standard(standard)
                .certificateType(dto.certificateType())
                .name(dto.name())
                .institution(dto.institution())
                .major(dto.major())
                .rank(dto.rank())
                .issueDate(dto.issueDate())
                .expiryDate(dto.expiryDate())
                .createdAt(LocalDateTime.now())
                .createdBy(CommonUtils.getCurrentUserName())
                .isDeleted(false)
                .version(1)
                .history(CommonUtils.MAPPER.createArrayNode())
                .tags(new HashSet<>())
                .validatedUserSkills(new HashSet<>())
                .build();

        if (dto.tagNames() != null && !dto.tagNames().isEmpty()) {
            Set<CertificateTagEntity> tagsToAssociate = new HashSet<>();
            for (String tagName : dto.tagNames()) {
                CertificateTagEntity tag = tagRepo.findByNameIgnoreCase(tagName)
                        .orElseGet(() -> tagRepo.save(CertificateTagEntity.builder().name(tagName).createdAt(LocalDateTime.now()).createdBy(CommonUtils.getCurrentUserName()).build()));
                tagsToAssociate.add(tag);
            }
            cert.setTags(tagsToAssociate);
        }

        CertificateEntity savedCert = certificateRepo.save(cert);

        if (dto.validatedUserSkillIds() != null && !dto.validatedUserSkillIds().isEmpty()) {
            for (Integer userSkillId : dto.validatedUserSkillIds()) {
                UserSkillEntity userSkill = userSkillRepo.findById(userSkillId)
                        .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "UserSkill ID không tìm thấy: " + userSkillId));
                if (!userSkill.getUser().getId().equals(user.getId())) {
                    throw new APIException(ErrorEnum.INVALID_REQUEST, "UserSkill ID " + userSkillId + " không thuộc về user " + user.getId());
                }
                userCertValidatesSkillRepo.save(UserCertificateValidatesUserSkill.builder().userCertificate(savedCert).userSkill(userSkill).createdAt(LocalDateTime.now()).createdBy(CommonUtils.getCurrentUserName()).build());
            }
        }
        if (file != null && !file.isEmpty()) {
            try {
                byte[] fileContent = file.getBytes();
                String originalFilename = file.getOriginalFilename();
                String contentType = file.getContentType();

                // 3. Gọi service bất đồng bộ với nội dung file đã được đọc
                asyncFileService.uploadCertificateFile(fileContent, originalFilename, contentType, savedCert.getId(), user.getId());

            } catch (IOException e) {
                throw new  APIException(ErrorEnum.STORAGE_ERROR);
            }
        }

        return  savedCert.getId();
    }

    @Override
    @Transactional
    public void updateCertificate(Integer id, CertificateDTO.UpdateCertificateRequest dto) {
        CertificateEntity cert = certificateRepo.findById(id)
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Certificate ID không tìm thấy: " + id));

        ObjectNode snap = CommonUtils.toCertificateSnapshot(cert);
        ArrayNode newHistory = CommonUtils.appendHistory(cert.getHistory(), snap);
        cert.setHistory(newHistory);

        if (dto.standardId() != null) {
            CertificateStandardEntity standard = standardRepo.findById(dto.standardId())
                    .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Certificate Standard ID không tìm thấy: " + dto.standardId()));
            cert.setStandard(standard);
        } else {
            cert.setStandard(null);
        }

        cert.setCertificateType(dto.certificateType());
        cert.setName(dto.name());
        cert.setInstitution(dto.institution());
        cert.setMajor(dto.major());
        cert.setRank(dto.rank());
        cert.setIssueDate(dto.issueDate());
        cert.setExpiryDate(dto.expiryDate());
        cert.setUpdatedAt(LocalDateTime.now());
        cert.setUpdatedBy(CommonUtils.getCurrentUserName());

        // <<< BỔ SUNG: Cập nhật Tags và UserSkill validations (logic đầy đủ)
        cert.getTags().clear();
        if (dto.tagNames() != null && !dto.tagNames().isEmpty()) {
            Set<CertificateTagEntity> tagsToAssociate = new HashSet<>();
            for (String tagName : dto.tagNames()) {
                CertificateTagEntity tag = tagRepo.findByNameIgnoreCase(tagName)
                        .orElseGet(() -> tagRepo.save(CertificateTagEntity.builder().name(tagName).createdAt(LocalDateTime.now()).createdBy(CommonUtils.getCurrentUserName()).build()));
                tagsToAssociate.add(tag);
            }
            cert.setTags(tagsToAssociate);
        }

        userCertValidatesSkillRepo.deleteByUserCertificateId(cert.getId());
        if (dto.validatedUserSkillIds() != null && !dto.validatedUserSkillIds().isEmpty()) {
            for (Integer userSkillId : dto.validatedUserSkillIds()) {
                UserSkillEntity userSkill = userSkillRepo.findById(userSkillId)
                        .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "UserSkill ID không tìm thấy: " + userSkillId));
                if (!userSkill.getUser().getId().equals(cert.getUser().getId())) {
                    throw new APIException(ErrorEnum.INVALID_REQUEST, "UserSkill ID " + userSkillId + " không thuộc về user của chứng chỉ.");
                }
                userCertValidatesSkillRepo.save(UserCertificateValidatesUserSkill.builder().userCertificate(cert).userSkill(userSkill).createdAt(LocalDateTime.now()).createdBy(CommonUtils.getCurrentUserName()).build());
            }
        }

        certificateRepo.save(cert);
    }

    @Override
    @Transactional
    public CertificateDTO.CertificateDetail getCertificateDetail(Integer id) {
        CertificateEntity cert = certificateRepo.findByIdAndIsDeletedFalse(id)
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Certificate ID không tìm thấy hoặc đã bị xóa: " + id));

        UserEntity user = cert.getUser();
        CertificateStandardEntity standard = cert.getStandard();

        Set<CertificateTagDTO.TagListItem> tagItems = cert.getTags().stream()
                .map(tag -> CertificateTagDTO.TagListItem.builder().id(tag.getId()).name(tag.getName()).description(tag.getDescription()).build())
                .collect(Collectors.toSet());

        List<UserCertificateValidatesUserSkill> validationLinks = userCertValidatesSkillRepo.findByUserCertificate_Id(cert.getId());
        Set<UserSkillDTO.USListItem> validatedUserSkillItems = validationLinks.stream()
                .map(link -> {
                    UserSkillEntity us = link.getUserSkill();
                    return UserSkillDTO.USListItem.builder()
                            .id(us.getId())
                            .skillId(us.getSkill().getId())
                            .skillName(us.getSkill().getName())
                            .isVerified(us.getIsVerified())
                            .description(us.getDescription())
                            .build();
                })
                .collect(Collectors.toSet());

        return CertificateDTO.CertificateDetail.builder()
                .id(cert.getId())
                .userId(user.getId())
                .userName(user.getUsername())
                .standardId(standard != null ? standard.getId() : null)
                .standardName(standard != null ? standard.getName() : null)
                .certificateType(cert.getCertificateType())
                .name(cert.getName())
                .institution(cert.getInstitution())
                .major(cert.getMajor())
                .rank(cert.getRank())
                .issueDate(cert.getIssueDate())
                .expiryDate(cert.getExpiryDate())
                .tags(tagItems)
                .validatedUserSkills(validatedUserSkillItems)
                .createdAt(cert.getCreatedAt())
                .createdBy(cert.getCreatedBy())
                .updatedAt(cert.getUpdatedAt())
                .updatedBy(cert.getUpdatedBy())
                .version(cert.getVersion())
                .isDeleted(cert.getIsDeleted())
                .build();
    }

    // <<< BỔ SUNG: Logic đầy đủ cho hàm delete
    @Override
    @Transactional
    public void deleteCertificate(Integer id) {
        CertificateEntity cert = certificateRepo.findById(id)
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Certificate ID không tìm thấy: " + id));

        ObjectNode snap = CommonUtils.toCertificateSnapshot(cert);
        ArrayNode newHistory = CommonUtils.appendHistory(cert.getHistory(), snap);
        cert.setHistory(newHistory);

        cert.setIsDeleted(true);
        cert.setUpdatedAt(LocalDateTime.now());
        cert.setUpdatedBy(CommonUtils.getCurrentUserName());
        certificateRepo.save(cert);
    }

    // <<< BỔ SUNG: Logic đầy đủ cho hàm list by user skill
    @Override
    @Transactional
    public PaginatedResponse<CertificateDTO.CertificateListItem> listCertificatesByUserSkill(
            Integer userSkillId, String sortBy, String sortDir, int page, int size) {

        userSkillRepo.findById(userSkillId)
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "UserSkill ID không tìm thấy: " + userSkillId));

        String effectiveSortBy = "userCertificate.issueDate";
        if ("name".equalsIgnoreCase(sortBy)) {
            effectiveSortBy = "userCertificate.name";
        } else if ("type".equalsIgnoreCase(sortBy)) {
            effectiveSortBy = "userCertificate.certificateType";
        }

        Sort sort = Sort.by(effectiveSortBy);
        sort = "desc".equalsIgnoreCase(sortDir) ? sort.descending() : sort.ascending();
        Pageable pageable = PageRequest.of(page, size, sort);

        Page<CertificateEntity> pageData = certificateRepo.findByUserSkillIdViaValidationLink(userSkillId, pageable);

        List<CertificateDTO.CertificateListItem> items = pageData.getContent().stream()
                .map(c -> {
                    String standardName = c.getStandard() != null ? c.getStandard().getName() : null;
                    return CertificateDTO.CertificateListItem.builder()
                            .id(c.getId())
                            .name(c.getName())
                            .standardName(standardName)
                            .certificateType(c.getCertificateType())
                            .institution(c.getInstitution())
                            .issueDate(c.getIssueDate())
                            .expiryDate(c.getExpiryDate())
                            .isDeleted(c.getIsDeleted())
                            .build();
                })
                .collect(Collectors.toList());

        return PaginatedResponse.<CertificateDTO.CertificateListItem>builder()
                .data(items)
                .currentPage(pageData.getNumber())
                .pageSize(pageData.getSize())
                .totalItems(pageData.getTotalElements())
                .totalPages(pageData.getTotalPages())
                .build();
    }

    // <<< BỔ SUNG: Logic đầy đủ cho hàm list by user
    @Override
    @Transactional
    public PaginatedResponse<CertificateDTO.CertificateListItem> listCertificatesByUser(
            Integer userId, String sortBy, String sortDir, int page, int size) {

        userRepo.findById(userId)
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "User ID không tìm thấy: " + userId));

        Sort sort = Sort.by(sortBy == null || sortBy.isBlank() ? "issueDate" : sortBy);
        sort = "desc".equalsIgnoreCase(sortDir) ? sort.descending() : sort.ascending();
        Pageable pageable = PageRequest.of(page, size, sort);

        Page<CertificateEntity> pageData = certificateRepo.findByUser_IdAndIsDeletedFalse(userId, pageable);

        List<CertificateDTO.CertificateListItem> items = pageData.getContent().stream()
                .map(c -> {
                    String standardName = c.getStandard() != null ? c.getStandard().getName() : null;
                    return CertificateDTO.CertificateListItem.builder()
                            .id(c.getId())
                            .name(c.getName())
                            .standardName(standardName)
                            .certificateType(c.getCertificateType())
                            .institution(c.getInstitution())
                            .issueDate(c.getIssueDate())
                            .expiryDate(c.getExpiryDate())
                            .isDeleted(c.getIsDeleted())
                            .build();
                })
                .collect(Collectors.toList());

        return PaginatedResponse.<CertificateDTO.CertificateListItem>builder()
                .data(items)
                .currentPage(pageData.getNumber())
                .pageSize(pageData.getSize())
                .totalItems(pageData.getTotalElements())
                .totalPages(pageData.getTotalPages())
                .build();
    }
}