package com.chp.chpers.dto;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;
import java.time.LocalDateTime;

public class NotificationDTO {

    // DTO cho client trả về
    @Getter @Setter @Builder
    public static class NotificationItem {
        private Long id; // ID của bản ghi status, không phải notification_id
        private String title;
        private String content;
        private String url;
        private JsonNode navigationPayload;
        private boolean isRead;
        private LocalDateTime createdAt;
    }

    // DTO để tạo thông báo thủ công
    @Getter @Setter
    public static class ManualCreateRequest {
        @NotBlank
        private String title;
        private String content;
        private String url;
        private JsonNode navigationPayload;
        @NotNull
        private JsonNode recipientCriteria; // JSON chứa { "type": "ROLE"|"DEPARTMENT"|"USER", "ids": [...] }
    }

    // DTO để cập nhật thông báo
    @Getter @Setter
    public static class UpdateNotificationRequest {
        @NotBlank(message = "Tiêu đề không được để trống")
        private String title;
        private String content;
        private String url;
        private JsonNode navigationPayload;
    }
}