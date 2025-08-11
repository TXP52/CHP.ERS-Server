package com.chp.chpers.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;

public class CompanyCategoryDTO {

    public record CreateCompanyCategoryRequest(
            @NotBlank(message = "Tên công ty không được để trống")
            @Size(max = 200, message = "Tên công ty không quá 200 ký tự")
            String companyName,

            @Size(max = 255, message = "Người liên hệ không quá 255 ký tự")
            String contactPerson,

            @Size(max = 255, message = "Email liên hệ không quá 255 ký tự")
            String contactEmail,

            String contactPhone,

            LocalDate startDate,
            LocalDate endDate
    ) {}

    public record UpdateCompanyCategoryRequest(
            @NotBlank(message = "Tên công ty không được để trống")
            @Size(max = 200, message = "Tên công ty không quá 200 ký tự")
            String companyName,

            @Size(max = 255, message = "Người liên hệ không quá 255 ký tự")
            String contactPerson,

            @Size(max = 255, message = "Email liên hệ không quá 255 ký tự")
            String contactEmail,

            String contactPhone,

            LocalDate startDate,
            LocalDate endDate
    ) {}

    @Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
    public static class CompanyCategoryDetail {
        private Integer id;
        private String companyName;
        private String contactPerson;
        private String contactEmail;
        private String contactPhone;
        private LocalDate startDate;
        private LocalDate endDate;
        private LocalDateTime createdAt;
        private String createdBy;
        private LocalDateTime updatedAt;
        private String updatedBy;
        private Integer version;
    }

    @Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
    public static class CompanyCategoryListItem {
        private Integer id;
        private String companyName;
        private String contactPerson;
        private String contactPhone;
    }
}