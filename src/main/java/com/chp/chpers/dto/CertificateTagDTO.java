package com.chp.chpers.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

public class CertificateTagDTO {

    public record CreateTagRequest(
            @NotBlank(message = "Tên tag không được để trống")
            @Size(max = 100, message = "Tên tag không quá 100 ký tự")
            String name,

            @Size(max = 500, message = "Mô tả tag không quá 500 ký tự")
            String description
    ) {}

    public record UpdateTagRequest(
            @NotBlank(message = "Tên tag không được để trống")
            @Size(max = 100, message = "Tên tag không quá 100 ký tự")
            String name,

            @Size(max = 500, message = "Mô tả tag không quá 500 ký tự")
            String description
    ) {}

    @Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
    public static class TagDetail {
        private Integer id;
        private String name;
        private String description;
        private LocalDateTime createdAt;
        private String createdBy;
        private LocalDateTime updatedAt;
        private String updatedBy;
    }

    @Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
    public static class TagListItem {
        private Integer id;
        private String name;
        private String description;
    }
}