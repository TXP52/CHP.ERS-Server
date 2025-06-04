package com.chp.chpers.dto;

import com.chp.chpers.common.constant.CertificateTypeEnum;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.Set;

public class CertificateTemplateDTO {

    public record CreateTemplateRequest(
            @NotBlank(message = "Tên mẫu chứng chỉ không được để trống")
            @Size(max = 255, message = "Tên mẫu không quá 255 ký tự")
            String name,

            @Size(max = 1000, message = "Mô tả không quá 1000 ký tự")
            String description,

            @Size(max = 255, message = "Tổ chức cấp không quá 255 ký tự")
            String issuingOrganization,

            CertificateTypeEnum defaultCertificateType,
            Integer defaultValidityMonths,
            Set<Integer> providedSkillIds // IDs of SkillEntity
    ) {}

    public record UpdateTemplateRequest(
            @NotBlank(message = "Tên mẫu chứng chỉ không được để trống")
            @Size(max = 255, message = "Tên mẫu không quá 255 ký tự")
            String name,

            @Size(max = 1000, message = "Mô tả không quá 1000 ký tự")
            String description,

            @Size(max = 255, message = "Tổ chức cấp không quá 255 ký tự")
            String issuingOrganization,

            CertificateTypeEnum defaultCertificateType,
            Integer defaultValidityMonths,
            Set<Integer> providedSkillIds // IDs of SkillEntity
    ) {}

    @Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
    public static class TemplateDetail {
        private Integer id;
        private String name;
        private String description;
        private String issuingOrganization;
        private CertificateTypeEnum defaultCertificateType;
        private Integer defaultValidityMonths;
        private Set<SkillDTO.SkillListItem> providedSkills; // Display associated skills
        private LocalDateTime createdAt;
        private String createdBy;
        private LocalDateTime updatedAt;
        private String updatedBy;
        private Integer version;
        private Boolean isDeleted;
    }

    @Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
    public static class TemplateListItem {
        private Integer id;
        private String name;
        private String issuingOrganization;
        private CertificateTypeEnum defaultCertificateType;
        private Boolean isDeleted;
    }
}