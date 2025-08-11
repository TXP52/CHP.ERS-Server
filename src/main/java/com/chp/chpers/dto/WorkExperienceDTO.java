// chp-cdc/chp-ers.server/CHP-CDC-CHP-ERS.Server-61e32690e6db178f1106ffb36679886be5e3096e/src/main/java/com/chp/chpers/dto/WorkExperienceDTO.java
package com.chp.chpers.dto;

import com.chp.chpers.common.constant.VerificationStatusEnum; // Thêm import
import com.chp.chpers.entity.CompanyCategoryEntity; // Cần import
import com.chp.chpers.entity.UserEntity; // Cần import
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

public class WorkExperienceDTO {

    public record CreateWorkExperienceRequest(
            @NotNull(message = "UserId không được để trống")
            Integer userId,

            @NotNull(message = "CompanyCategoryId không được để trống")
            Integer companyCategoryId,

            String companyNameSnapshot,

            @NotBlank(message = "Chức danh không được để trống")
            String positionTitle,

            String jobDescription,

            @NotNull(message = "Ngày bắt đầu không được để trống")
            @PastOrPresent(message = "Ngày bắt đầu phải là quá khứ hoặc hiện tại")
            LocalDate startDate,

            LocalDate endDate, // Có thể null

            Boolean isCurrentJob,

            String achievements
    ) {}

    public record UpdateWorkExperienceRequest(
            @NotNull(message = "CompanyCategoryId không được để trống")
            Integer companyCategoryId,

            String companyNameSnapshot,

            @NotBlank(message = "Chức danh không được để trống")
            String positionTitle,

            String jobDescription,

            @NotNull(message = "Ngày bắt đầu không được để trống")
            @PastOrPresent(message = "Ngày bắt đầu phải là quá khứ hoặc hiện tại")
            LocalDate startDate,

            LocalDate endDate,

            Boolean isCurrentJob,

            String achievements
    ) {}

    @Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
    public static class WorkExperienceDetail {
        private Integer id;
        private Integer userId;
        private String userName;
        private Integer companyCategoryId;
        private String companyCategoryName;
        private String companyNameSnapshot;
        private String positionTitle;
        private String jobDescription;
        private LocalDate startDate;
        private LocalDate endDate;
        private Boolean isCurrentJob;
        private String achievements;

        private VerificationStatusEnum verificationStatus;
        private String verifiedBy;
        private LocalDateTime verifiedAt;
        private String verificationNotes;

        private LocalDateTime createdAt;
        private String createdBy;
        private LocalDateTime updatedAt;
        private String updatedBy;
        private Integer version;
    }

    @Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
    public static class WorkExperienceListItem {
        private Integer id;
        private String companyNameSnapshot;
        private String positionTitle;
        private LocalDate startDate;
        private LocalDate endDate;
        private Boolean isCurrentJob;

        private VerificationStatusEnum verificationStatus;
    }
}