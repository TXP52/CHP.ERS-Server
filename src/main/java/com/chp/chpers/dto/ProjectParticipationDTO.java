package com.chp.chpers.dto;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;

public class ProjectParticipationDTO {

    public record CreateProjectParticipationRequest(
            @NotNull(message = "UserId không được để trống")
            Integer userId,

            @NotNull(message = "ProjectCategoryId không được để trống")
            Integer projectCategoryId,

            Integer workedForCompanyCategoryId, // Nullable

            String projectNameSnapshot, // Backend tự điền hoặc front-end gửi

            @NotBlank(message = "Vai trò trong dự án không được để trống")
            String projectRole,

            String responsibilities,

            @NotNull(message = "Ngày bắt đầu không được để trống")
            @PastOrPresent(message = "Ngày bắt đầu phải là quá khứ hoặc hiện tại")
            LocalDate startDate,

            LocalDate endDate, // Nullable

            Integer teamSize,
            String technologiesUsed,
            String achievements
    ) {}

    public record UpdateProjectParticipationRequest(
            @NotNull(message = "ProjectCategoryId không được để trống")
            Integer projectCategoryId,

            Integer workedForCompanyCategoryId, // Nullable

            String projectNameSnapshot,

            @NotBlank(message = "Vai trò trong dự án không được để trống")
            String projectRole,

            String responsibilities,

            @NotNull(message = "Ngày bắt đầu không được để trống")
            @PastOrPresent(message = "Ngày bắt đầu phải là quá khứ hoặc hiện tại")
            LocalDate startDate,

            LocalDate endDate,

            Integer teamSize,
            String technologiesUsed,
            String achievements
    ) {}

    @Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
    public static class ProjectParticipationDetail {
        private Integer id;
        private Integer userId;
        private String userName;
        private Integer projectCategoryId;
        private String projectCategoryName;
        private Integer workedForCompanyCategoryId;
        private String workedForCompanyCategoryName; // Tên công ty (nếu có)
        private String projectNameSnapshot;
        private String projectRole;
        private String responsibilities;
        private LocalDate startDate;
        private LocalDate endDate;
        private Integer teamSize;
        private String technologiesUsed;
        private String achievements;
        private LocalDateTime createdAt;
        private String createdBy;
        private LocalDateTime updatedAt;
        private String updatedBy;
        private Integer version;
    }

    @Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
    public static class ProjectParticipationListItem {
        private Integer id;
        private String projectNameSnapshot;
        private String projectRole;
        private LocalDate startDate;
        private LocalDate endDate;
        private String technologiesUsed;
    }
}