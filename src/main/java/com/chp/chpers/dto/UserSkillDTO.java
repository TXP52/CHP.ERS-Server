package com.chp.chpers.dto;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.time.LocalDateTime;
import java.util.List;

public class UserSkillDTO {

    /* ========== CreateRequest (userId, skillId, isVerified, description) ========== */
    public record CreateRequest(
            @NotNull(message = "UserId không được để trống")
            Integer userId,

            @NotNull(message = "SkillId không được để trống")
            Integer skillId,

            @NotNull(message = "isVerified không được để trống")
            Boolean isVerified,

            String description
    ) {}

    /* ========== UpdateRequest (chỉ cập nhật isVerified và description) ========== */
    public record UpdateRequest(
            @NotNull(message = "isVerified không được để trống")
            Boolean isVerified,

            String description
    ) {}

    /* ========== Detail (trả hết metadata + version + history) ========== */
    @Getter @Setter @AllArgsConstructor @NoArgsConstructor @Builder
    public static class Detail {
        private Integer id;
        private Integer userId;
        private Integer skillId;
        private String skillName;
        private Boolean isVerified;
        private String description;

        private LocalDateTime createdAt;
        private String createdBy;
        private LocalDateTime updatedAt;
        private String updatedBy;

        private Integer version;
        private JsonNode history;
    }

    /* ========== ListItem ========== */
    @Getter @Setter @AllArgsConstructor @NoArgsConstructor @Builder
    public static class ListItem {
        private Integer id;
        private Integer skillId;
        private String skillName;
        private Boolean isVerified;
        private String description;
    }

    // ListResponse dùng PaginatedResponse<UserSkillDTO.ListItem>
}
