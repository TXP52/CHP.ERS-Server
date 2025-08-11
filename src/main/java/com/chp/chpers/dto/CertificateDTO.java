// chp-cdc/chp-ers.server/CHP-CDC-CHP-ERS.Server-61e32690e6db178f1106ffb36679886be5e3096e/src/main/java/com/chp/chpers/dto/CertificateDTO.java
package com.chp.chpers.dto;

import com.chp.chpers.common.constant.CertificateTypeEnum;
import com.chp.chpers.common.constant.VerificationStatusEnum; // Thêm import
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Set;

public class CertificateDTO {

    public record CreateCertificateRequest(
            @NotNull(message = "User ID không được để trống")
            Integer userId,

            @NotNull(message = "Loại chứng chỉ không được để trống")
            CertificateTypeEnum certificateType,

            @NotBlank(message = "Tên chứng chỉ không được để trống")
            @Size(max = 255)
            String name,

            @Size(max = 255)
            String institution,

            @Size(max = 255)
            String major,

            @Size(max = 100)
            String rank,

            @NotNull(message = "Ngày cấp không được để trống")
            LocalDate issueDate,

            LocalDate expiryDate,

            Set<String> tagNames,

            String fileUrl
    ) {}

    public record UpdateCertificateRequest(
            @NotNull(message = "Loại chứng chỉ không được để trống")
            CertificateTypeEnum certificateType,

            @NotBlank(message = "Tên chứng chỉ không được để trống")
            @Size(max = 255)
            String name,

            @Size(max = 255)
            String institution,

            @Size(max = 255)
            String major,

            @Size(max = 100)
            String rank,

            @NotNull(message = "Ngày cấp không được để trống")
            LocalDate issueDate,

            LocalDate expiryDate,

            Set<String> tagNames,
            Set<Integer> validatedUserSkillIds,

            String fileUrl

    ) {}

    @Getter @Setter @AllArgsConstructor @NoArgsConstructor @Builder
    public static class CertificateDetail {
        private Integer id;
        private Integer userId;
        private String userName;

        private CertificateTypeEnum certificateType;
        private String name;
        private String institution;

        private String major;
        private String rank;

        private LocalDate issueDate;
        private LocalDate expiryDate;

        private Set<CertificateTagDTO.TagListItem> tags;
        private Set<UserSkillDTO.USListItem> validatedUserSkills;

        private String fileUrl;

        // <<< BẮT ĐẦU THÊM CÁC TRƯỜNG MỚI >>>
        private VerificationStatusEnum verificationStatus;
        private String verifiedBy;
        private LocalDateTime verifiedAt;
        private String verificationNotes;
        // <<< KẾT THÚC THÊM CÁC TRƯỜNG MỚI >>>

        private LocalDateTime createdAt;
        private String createdBy;
        private LocalDateTime updatedAt;
        private String updatedBy;
        private Integer version;
        private Boolean isDeleted;
    }

    @Getter @Setter @AllArgsConstructor @NoArgsConstructor @Builder
    public static class CertificateListItem {
        private Integer id;
        private String name;
        private String standardName;
        private CertificateTypeEnum certificateType;
        private String institution;
        private LocalDate issueDate;
        private LocalDate expiryDate;
        private Boolean isDeleted;

        private VerificationStatusEnum verificationStatus;
    }
}