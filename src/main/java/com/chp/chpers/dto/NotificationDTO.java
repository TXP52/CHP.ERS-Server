// chp-cdc/chp-ers.server/CHP-CDC-CHP-ERS.Server-ad563089424b57e64a74368b8a17be888282d691/src/main/java/com/chp/chpers/dto/NotificationDTO.java
package com.chp.chpers.dto;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public class NotificationDTO {

    // DTO cho client trả về
    @Getter @Setter @Builder
    public static class NotificationItem {
        private Long id;
        private String title;
        private String content;
        private String url;
        private JsonNode navigationPayload;
        private boolean isRead;
        private LocalDateTime createdAt;
    }


    @Getter @Setter @Builder
    public static class NotificationListItemForAdmin {
        private Integer id;
        private String title;
        private String content;
        private String notificationType; // TARGETED or BROADCAST
        private String createdBy;
        private LocalDateTime createdAt;
        private Boolean isDeleted;
    }


    // =================== DTOs FOR ADMIN ===================

    public record CreateTemplateRequest(
            @NotBlank String eventType,
            @NotBlank String channel,
            @NotBlank String titleTemplate,
            @NotBlank String contentTemplate,
            @NotBlank String recipientType,
            JsonNode recipientCriteria,
            @NotNull Boolean isActive
    ) {}

    public record UpdateTemplateRequest(
            @NotBlank String channel,
            @NotBlank String titleTemplate,
            @NotBlank String contentTemplate,
            @NotBlank String recipientType,
            JsonNode recipientCriteria,
            @NotNull Boolean isActive
    ) {}

    /**
     * DTO rút gọn, chỉ chứa thông tin cần thiết cho danh sách.
     */
    @Getter @Setter @Builder
    public static class TemplateListItem {
        private Integer id;
        private String eventType;
        private String channel;
        private String titleTemplate;
        private String recipientType;
        private Boolean isActive;
        private LocalDateTime updatedAt;
    }

    /**
     * DTO đầy đủ thông tin cho trang chi tiết.
     */
    @Getter @Setter @Builder
    public static class TemplateDetail {
        private Integer id;
        private String eventType;
        private String channel;
        private String titleTemplate;
        private String contentTemplate; // <- Chi tiết hơn
        private String recipientType;
        private JsonNode recipientCriteria; // <- Chi tiết hơn
        private Boolean isActive;
        private LocalDateTime createdAt;
        private LocalDateTime updatedAt;
    }

    public record MarkAsReadRequest(
            @NotEmpty(message = "Danh sách ID không được để trống")
            List<Long> ids
    ) {}

    public record AdminNotificationFilterRequest(
            String searchTerm,      // Tìm kiếm trong title hoặc content
            String notificationType, // Lọc theo 'TARGETED' hoặc 'BROADCAST'
            LocalDate createdAtFrom, // Lọc theo ngày tạo
            LocalDate createdAtTo,
            Boolean isDeleted,       // Lọc theo trạng thái đã xóa
            Boolean isManualOnly,    // <-- THÊM TRƯỜNG MỚI ĐỂ LỌC

            // Phân trang và Sắp xếp
            Integer page,
            Integer size,
            String sortBy,
            String sortDir
    ) {
        public int getPage() { return (page == null || page < 0) ? 0 : page; }
        public int getSize() { return (size == null || size <= 0) ? 10 : size; }
        public String getSortBy() { return (sortBy == null || sortBy.isBlank()) ? "createdAt" : sortBy; }
        public String getSortDir() { return (sortDir == null || sortDir.isBlank()) ? "desc" : sortDir; }
    }

    // DTO để tạo thông báo thủ công
    @Getter @Setter
    public static class ManualCreateRequest {
        @NotBlank(message = "Tiêu đề không được để trống")
        private String title;
        private String content;
        private String url;
        private JsonNode navigationPayload;

        private List<Integer> userIds;
        private List<Integer> roleIds;
        private List<Integer> departmentIds;
        private List<Integer> companyIds;
        private List<Integer> projectIds;
        private Boolean sendToAll;
    }

    // DTO để cập nhật thông báo
    @Getter @Setter
    public static class UpdateNotificationRequest {
        @NotBlank(message = "Tiêu đề không được để trống")
        private String title;
        private String content;
        private String url;
        private JsonNode navigationPayload;

        private List<Integer> userIds;
        private List<Integer> roleIds;
        private List<Integer> departmentIds;
        private List<Integer> companyIds;
        private List<Integer> projectIds;
        private Boolean sendToAll;
    }
}