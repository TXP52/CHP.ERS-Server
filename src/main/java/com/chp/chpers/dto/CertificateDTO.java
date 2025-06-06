package com.chp.chpers.dto;

import com.chp.chpers.common.constant.CertificateTypeEnum;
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

            // <<< THAY ĐỔI: Đổi tên và làm rõ vai trò
            Integer standardId, // Optional: User có thể chọn một chuẩn có sẵn

            @NotNull(message = "Loại chứng chỉ không được để trống")
            CertificateTypeEnum certificateType,

            @NotBlank(message = "Tên chứng chỉ không được để trống")
            @Size(max = 255)
            String name,

            @Size(max = 255)
            String institution,

            // <<< THAY ĐỔI: Bổ sung các trường mới
            @Size(max = 255)
            String major,

            @Size(max = 100)
            String rank,

            @NotNull(message = "Ngày cấp không được để trống")
            LocalDate issueDate,

            LocalDate expiryDate,

            Set<String> tagNames,
            Set<Integer> validatedUserSkillIds
    ) {}

    public record UpdateCertificateRequest(
            Integer standardId,

            @NotNull(message = "Loại chứng chỉ không được để trống")
            CertificateTypeEnum certificateType,

            @NotBlank(message = "Tên chứng chỉ không được để trống")
            @Size(max = 255)
            String name,

            @Size(max = 255)
            String institution,

            // <<< THAY ĐỔI: Bổ sung các trường mới
            @Size(max = 255)
            String major,

            @Size(max = 100)
            String rank,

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
        private String userName;

        // <<< THAY ĐỔI: Cập nhật tên trường
        private Integer standardId;
        private String standardName;

        private CertificateTypeEnum certificateType;
        private String name;
        private String institution;

        // <<< THAY ĐỔI: Bổ sung các trường mới
        private String major;
        private String rank;

        private LocalDate issueDate;
        private LocalDate expiryDate;

        private Set<CertificateTagDTO.TagListItem> tags;
        private Set<UserSkillDTO.USListItem> validatedUserSkills;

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
        // <<< THAY ĐỔI: Cập nhật tên trường
        private String standardName;
        private CertificateTypeEnum certificateType;
        private String institution;
        private LocalDate issueDate;
        private LocalDate expiryDate;
        private Boolean isDeleted;
    }
}