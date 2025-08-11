// chp-cdc/chp-ers.server/CHP-CDC-CHP-ERS.Server-61e32690e6db178f1106ffb36679886be5e3096e/src/main/java/com/chp/chpers/dto/UserSkillDTO.java
package com.chp.chpers.dto;

import com.chp.chpers.common.constant.VerificationStatusEnum; // Thêm import
import com.fasterxml.jackson.databind.JsonNode;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.time.LocalDateTime;
import java.util.List;

public class UserSkillDTO {

    /* ========== CreateRequest ========== */
    public record CreateUSRequest(
            @NotNull(message = "SkillId không được để trống")
            Integer skillId,
            String description
    ) {}

    /* ========== UpdateRequest (Chỉ cho phép cập nhật mô tả) ========== */
    public record UpdateUSRequest(
            String description
    ) {}

    /* ========== Detail (trả hết metadata + version + history) ========== */
    @Getter @Setter @AllArgsConstructor @NoArgsConstructor @Builder
    public static class USDetail {
        private Integer id;
        private Integer userId;
        private Integer skillId;
        private String skillName;
        private Boolean isVerified; // Giữ lại trường này
        private String description;

        // <<< THÊM CÁC TRƯỜNG MỚI >>>
        private VerificationStatusEnum verificationStatus;
        private String verifiedBy;
        private LocalDateTime verifiedAt;
        private String verificationNotes;

        private LocalDateTime createdAt;
        private String createdBy;
        private LocalDateTime updatedAt;
        private String updatedBy;
    }

    /* ========== ListItem ========== */
    @Getter @Setter @AllArgsConstructor @NoArgsConstructor @Builder
    public static class USListItem {
        private Integer id;
        private Integer skillId;
        private String skillName;
        private Boolean isVerified; // Giữ lại trường này
        private String description;

        // <<< THÊM TRƯỜNG MỚI >>>
        private VerificationStatusEnum verificationStatus;
    }
}