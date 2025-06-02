package com.chp.chpers.dto;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public class ExperienceDTO {

    /* ========== CreateRequest ========== */
    public record CreateExperienceRequest(
            Integer userSkillId,  // optional

            @NotBlank(message = "Tên công ty không được để trống")
            String companyName,

            @NotBlank(message = "Role title không được để trống")
            String roleTitle,

            String contactPerson,
            String contactEmail,
            String contactPhone,

            @NotNull(message = "Ngày bắt đầu không được để trống")
            LocalDate startDate,

            LocalDate endDate,

            String description
    ) {}

    /* ========== UpdateRequest ========== */
    public record UpdateExperienceRequest(
            Integer userSkillId,  // optional

            @NotBlank(message = "Tên công ty không được để trống")
            String companyName,

            @NotBlank(message = "Role title không được để trống")
            String roleTitle,

            String contactPerson,
            String contactEmail,
            String contactPhone,

            @NotNull(message = "Ngày bắt đầu không được để trống")
            LocalDate startDate,

            LocalDate endDate,

            String description
    ) {}

    /* ========== Detail ========== */
    @Getter @Setter @AllArgsConstructor @NoArgsConstructor @Builder
    public static class ExperienceDetail {
        private Integer id;
        private Integer userSkillId;
        private Integer userId;
        private Integer skillId;

        private String companyName;
        private String roleTitle;
        private String contactPerson;
        private String contactEmail;
        private String contactPhone;

        private LocalDate startDate;
        private LocalDate endDate;
        private String description;

        private LocalDateTime createdAt;
        private String createdBy;
        private LocalDateTime updatedAt;
        private String updatedBy;


    }

    /* ========== ListItem ========== */
    @Getter @Setter @AllArgsConstructor @NoArgsConstructor @Builder
    public static class ExperienceListItem {
        private Integer id;
        private String companyName;
        private String roleTitle;
        private LocalDate startDate;
        private LocalDate endDate;
        private Boolean isDeleted;
    }

    // ListResponse dùng PaginatedResponse<ExperienceDTO.ExperienceListItem>
}
