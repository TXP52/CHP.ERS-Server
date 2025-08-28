package com.chp.chpers.dto;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.time.LocalDateTime;
import java.util.List;

public class SkillDTO {

    /* ========== CreateRequest (không có id, không có history/version) ========== */
    public record CreateSkillRequest(
            @NotBlank(message = "Tên kỹ năng không được để trống")
            @Size(max = 100, message = "Tên kỹ năng không được quá 255 ký tự")
            String name,

            @Size(max = 500, message = "Mô tả kỹ năng không được quá 500 ký tự")
            String description
    ) {}

    /* ========== UpdateRequest (không có id) ========== */
    public record UpdateSkillRequest(
            @NotBlank(message = "Tên kỹ năng không được để trống")
            String name,

            String description
    ) {}

    /* ========== Detail (trả đầy đủ, bao gồm metadata + version + history) ========== */
    @Getter @Setter @AllArgsConstructor @NoArgsConstructor @Builder
    public static class SkillDetail {
        private Integer id;
        private String name;
        private String description;
        private LocalDateTime createdAt;
        private String createdBy;
        private LocalDateTime updatedAt;
        private String updatedBy;
        // Optional: Thêm danh sách các Template liên quan nếu cần
        // private Set<CertificateStandardDTO.TemplateListItem> relatedCertificateTemplates;
    }

    /* ========== ListItem (nhỏ gọn, dùng cho list) ========== */
    @Getter @Setter @AllArgsConstructor @NoArgsConstructor @Builder
    public static class SkillListItem {
        private Integer id;
        private String name;
        private String description;
    }

    /* ========== ListResponse sẽ không dùng record nữa, mà thay bằng PaginatedResponse<ListItem> ========== */
    // Ta sẽ dùng PaginatedResponse<SkillDTO.SkillListItem> trong controller/service
}
