package com.chp.chpers.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

public class PastProjectDTO {

    public record CreateProjectRequest(
            @NotNull(message = "UserId không được để trống")
            Integer userId,

            Integer experienceId,

            @NotBlank(message = "Tên công ty không được để trống")
            String companyName,

            @NotBlank(message = "Tên dự án không được để trống")
            String projectName,

            String roleTitle,
            Integer constructionLevel,
            String projectType,
            LocalDate startDate,
            LocalDate endDate,
            String description
    ) {}

    public record UpdateProjectRequest(
            @NotNull(message = "UserId không được để trống")
            Integer userId,

            Integer experienceId,

            @NotBlank(message = "Tên công ty không được để trống")
            String companyName,

            @NotBlank(message = "Tên dự án không được để trống")
            String projectName,

            String roleTitle,
            Integer constructionLevel,
            String projectType,
            LocalDate startDate,
            LocalDate endDate,
            String description
    ) {}

    @Getter
    @Setter
    @AllArgsConstructor
    @NoArgsConstructor
    @Builder
    public static class ProjectDetail {
        private Integer id;
        private Integer userId;
        private Integer experienceId;
        private String companyName;
        private String projectName;
        private String roleTitle;
        private Integer constructionLevel;
        private String projectType;
        private LocalDate startDate;
        private LocalDate endDate;
        private String description;
        private LocalDateTime createdAt;
        private String createdBy;
        private LocalDateTime updatedAt;
        private String updatedBy;
    }

    @Getter
    @Setter
    @AllArgsConstructor
    @NoArgsConstructor
    @Builder
    public static class ProjectListItem {
        private Integer id;
        private String companyName;
        private String projectName;
        private Integer constructionLevel;
        private String projectType;
        private LocalDate startDate;
        private LocalDate endDate;
        private Boolean isDeleted;
    }

    // PaginatedResponse<PastProjectDTO.ProjectListItem>
}
