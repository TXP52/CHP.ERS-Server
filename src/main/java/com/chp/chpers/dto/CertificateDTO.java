package com.chp.chpers.dto;

import com.chp.chpers.common.constant.CertificateTypeEnum; //
import com.fasterxml.jackson.databind.JsonNode; //
import jakarta.validation.constraints.NotBlank; //
import jakarta.validation.constraints.NotNull; //
import jakarta.validation.constraints.Size;
import lombok.*; //

import java.time.LocalDate; //
import java.time.LocalDateTime; //
import java.util.List; //
import java.util.Set;

public class CertificateDTO {

    public record CreateCertificateRequest(
            @NotNull(message = "User ID không được để trống")
            Integer userId,

            Integer certificateTemplateId, // Optional: User can select a template

            @NotNull(message = "Loại chứng chỉ không được để trống")
            CertificateTypeEnum certificateType, // Can be overridden or set if no template

            @NotBlank(message = "Tên chứng chỉ không được để trống")
            @Size(max = 255)
            String name, // Specific name on the certificate

            @Size(max = 255)
            String institution, // Specific issuing institution

            @NotNull(message = "Ngày cấp không được để trống")
            LocalDate issueDate,

            LocalDate expiryDate, // Optional

            Set<String> tagNames, // Names of tags to associate
            Set<Integer> validatedUserSkillIds // IDs of UserSkillEntity this certificate validates
    ) {}

    public record UpdateCertificateRequest(
            // userId is path variable, not updatable here
            Integer certificateTemplateId,

            @NotNull(message = "Loại chứng chỉ không được để trống")
            CertificateTypeEnum certificateType,

            @NotBlank(message = "Tên chứng chỉ không được để trống")
            @Size(max = 255)
            String name,

            @Size(max = 255)
            String institution,

            @NotNull(message = "Ngày cấp không được để trống")
            LocalDate issueDate,

            LocalDate expiryDate,

            Set<String> tagNames,
            Set<Integer> validatedUserSkillIds
    ) {}

    @Getter @Setter @AllArgsConstructor @NoArgsConstructor @Builder
    public static class CertificateDetail {
        private Integer id;
        private Integer userId;
        private String userName; // For display

        private Integer certificateTemplateId;
        private String certificateTemplateName; // Name from the template

        private CertificateTypeEnum certificateType;
        private String name; // Specific name on this certificate instance
        private String institution; // Specific institution for this instance

        private LocalDate issueDate;
        private LocalDate expiryDate;

        private Set<CertificateTagDTO.TagListItem> tags;
        private Set<UserSkillDTO.USListItem> validatedUserSkills; // UserSkills validated by this certificate

        private LocalDateTime createdAt;
        private String createdBy;
        private LocalDateTime updatedAt;
        private String updatedBy;
        private Integer version;
        private Boolean isDeleted;
        // private JsonNode history; // Usually not sent in detail DTO unless specifically requested
    }

    @Getter @Setter @AllArgsConstructor @NoArgsConstructor @Builder
    public static class CertificateListItem {
        private Integer id;
        private String name; // Specific name or template name as fallback
        private String certificateTemplateName;
        private CertificateTypeEnum certificateType;
        private String institution;
        private LocalDate issueDate;
        private LocalDate expiryDate;
        private Boolean isDeleted;
        // Could add a few prominent tag names or count of validated skills
    }
}