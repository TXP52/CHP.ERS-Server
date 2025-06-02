package com.chp.chpers.dto;

import com.chp.chpers.common.constant.CertificateTypeEnum;
import com.fasterxml.jackson.databind.JsonNode;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public class CertificateDTO {

    /* ========== CreateRequest ========== */
    public record CreateRequest(
            Integer userSkillId,  // optional

            @NotNull(message = "Loại chứng chỉ không được để trống")
            CertificateTypeEnum certificateType,

            @NotBlank(message = "Tên chứng chỉ không được để trống")
            String name,

            String institution,

            @NotNull(message = "Ngày cấp không được để trống")
            LocalDate issueDate,

            LocalDate expiryDate
    ) {}

    /* ========== UpdateRequest ========== */
    public record UpdateRequest(
            Integer userSkillId,  // optional

            @NotNull(message = "Loại chứng chỉ không được để trống")
            CertificateTypeEnum certificateType,

            @NotBlank(message = "Tên chứng chỉ không được để trống")
            String name,

            String institution,

            @NotNull(message = "Ngày cấp không được để trống")
            LocalDate issueDate,

            LocalDate expiryDate
    ) {}

    /* ========== Detail (metadata + version + history) ========== */
    @Getter @Setter @AllArgsConstructor @NoArgsConstructor @Builder
    public static class Detail {
        private Integer id;
        private Integer userSkillId;
        private Integer userId;
        private Integer skillId;

        private CertificateTypeEnum certificateType;
        private String name;
        private String institution;
        private LocalDate issueDate;
        private LocalDate expiryDate;

        private LocalDateTime createdAt;
        private String createdBy;
        private LocalDateTime updatedAt;
        private String updatedBy;

        private Boolean isDeleted;
        private Integer version;
        private JsonNode history;
    }

    /* ========== ListItem ========== */
    @Getter @Setter @AllArgsConstructor @NoArgsConstructor @Builder
    public static class ListItem {
        private Integer id;
        private CertificateTypeEnum certificateType;
        private String name;
        private String institution;
        private LocalDate issueDate;
        private LocalDate expiryDate;
        private Boolean isDeleted;
    }

    // ListResponse dùng PaginatedResponse<CertificateDTO.ListItem>
}
