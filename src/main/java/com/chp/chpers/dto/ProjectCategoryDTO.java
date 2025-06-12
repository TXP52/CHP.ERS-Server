package com.chp.chpers.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

public class ProjectCategoryDTO {

    public record CreateProjectCategoryRequest(
            @NotBlank(message = "Tên loại dự án không được để trống")
            @Size(max = 200, message = "Tên loại dự án không quá 200 ký tự")
            String projectName,

            Integer constructionLevel,

            @Size(max = 100, message = "Loại dự án không quá 100 ký tự")
            String projectType,

            @Size(max = 500, message = "Mô tả không quá 500 ký tự")
            String description
    ) {}

    public record UpdateProjectCategoryRequest(
            @NotBlank(message = "Tên loại dự án không được để trống")
            @Size(max = 200, message = "Tên loại dự án không quá 200 ký tự")
            String projectName,

            Integer constructionLevel,

            @Size(max = 100, message = "Loại dự án không quá 100 ký tự")
            String projectType,

            @Size(max = 500, message = "Mô tả không quá 500 ký tự")
            String description
    ) {}

    @Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
    public static class ProjectCategoryDetail {
        private Integer id;
        private String projectName;
        private Integer constructionLevel;
        private String projectType;
        private String description;
        private LocalDateTime createdAt;
        private String createdBy;
        private LocalDateTime updatedAt;
        private String updatedBy;
        private Integer version;
    }

    @Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
    public static class ProjectCategoryListItem {
        private Integer id;
        private String projectName;
        private String projectType;
        private String description;
    }
}