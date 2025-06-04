package com.chp.chpers.dto;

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

    // DTO cho việc tạo mới kinh nghiệm làm việc
    public record CreateWorkExperienceRequest(
            @NotNull(message = "UserId không được để trống")
            Integer userId,

            @NotNull(message = "CompanyCategoryId không được để trống")
            Integer companyCategoryId,

            String companyNameSnapshot, // Có thể để backend tự điền hoặc front-end gửi lên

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

    // DTO cho việc cập nhật kinh nghiệm làm việc
    public record UpdateWorkExperienceRequest(
            // UserId không cần ở đây vì sẽ lấy từ path, và không cho phép thay đổi user của work_experience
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

    // DTO chi tiết kinh nghiệm làm việc
    @Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
    public static class WorkExperienceDetail {
        private Integer id;
        private Integer userId;
        private String userName; // Tên user để hiển thị
        private Integer companyCategoryId;
        private String companyCategoryName; // Tên company category để hiển thị
        private String companyNameSnapshot;
        private String positionTitle;
        private String jobDescription;
        private LocalDate startDate;
        private LocalDate endDate;
        private Boolean isCurrentJob;
        private String achievements;
        private LocalDateTime createdAt;
        private String createdBy;
        private LocalDateTime updatedAt;
        private String updatedBy;
        private Integer version;
        // private JsonNode history; // Có thể không cần trả history trong DTO chi tiết thông thường
    }

    // DTO cho item trong danh sách kinh nghiệm làm việc (phân trang)
    @Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
    public static class WorkExperienceListItem {
        private Integer id;
        private String companyNameSnapshot; // Hoặc tên từ CompanyCategory
        private String positionTitle;
        private LocalDate startDate;
        private LocalDate endDate;
        private Boolean isCurrentJob;
    }
}