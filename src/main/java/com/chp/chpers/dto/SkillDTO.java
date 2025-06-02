package com.chp.chpers.dto;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.validation.constraints.NotBlank;
import lombok.*;

import java.time.LocalDateTime;
import java.util.List;

public class SkillDTO {

    /* ========== CreateRequest (không có id, không có history/version) ========== */
    public record CreateRequest(
            @NotBlank(message = "Tên kỹ năng không được để trống")
            String name,

            String description
    ) {}

    /* ========== UpdateRequest (không có id) ========== */
    public record UpdateRequest(
            @NotBlank(message = "Tên kỹ năng không được để trống")
            String name,

            String description
    ) {}

    /* ========== Detail (trả đầy đủ, bao gồm metadata + version + history) ========== */
    @Getter @Setter @AllArgsConstructor @NoArgsConstructor @Builder
    public static class Detail {
        private Integer id;
        private String name;
        private String description;

        private LocalDateTime createdAt;
        private String createdBy;
        private LocalDateTime updatedAt;
        private String updatedBy;

        private Integer version;
        private JsonNode history;
    }

    /* ========== ListItem (nhỏ gọn, dùng cho list) ========== */
    @Getter @Setter @AllArgsConstructor @NoArgsConstructor @Builder
    public static class ListItem {
        private Integer id;
        private String name;
        // có thể thêm short description nếu cần
    }

    /* ========== ListResponse sẽ không dùng record nữa, mà thay bằng PaginatedResponse<ListItem> ========== */
    // Ta sẽ dùng PaginatedResponse<SkillDTO.ListItem> trong controller/service
}
