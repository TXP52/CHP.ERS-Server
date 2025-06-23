package com.chp.chpers.dto;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;
import java.util.Set; // Thêm import

public class ApprovalDTO {

    /**
     * DTO hiển thị trong danh sách các yêu cầu.
     */
    public record ApprovalRequestListItem(
            Long id,
            String requestType,
            String description,
            Integer status,
            String requesterUsername,
            LocalDateTime createdAt
    ) {}

    /**
     * DTO hiển thị chi tiết một yêu cầu.
     */
    public record ApprovalRequestDetail(
            Long id,
            String requestType,
            String description,
            Integer status,
            String requesterUsername,
            LocalDateTime createdAt,
            Integer assigneeId,
            String assigneeUsername,
            // ----- THAY ĐỔI: Chuyển từ một role sang một danh sách tên role -----
            Set<String> assigneeRoleNames,
            // ----------------------------------------------------------------
            String processedByUsername,
            LocalDateTime processedAt,
            String notes,
            JsonNode payload,
            JsonNode history
    ) {}

    /**
     * DTO dùng khi từ chối một yêu cầu.
     */
    public record RejectionRequest(
            @NotBlank(message = "Lý do từ chối không được để trống")
            String reason
    ) {}

    /**
     * DTO dùng khi người gửi muốn chỉnh sửa lại yêu cầu đang chờ duyệt.
     */
    public record UpdateRequest(
            @NotNull(message = "Nội dung (payload) mới không được để trống")
            JsonNode payload,
            String notes
    ) {}
}