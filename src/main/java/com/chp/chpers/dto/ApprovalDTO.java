package com.chp.chpers.dto;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;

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
            String assigneeUsername, // Cần join để lấy tên
            Integer assigneeRoleId,
            String assigneeRoleName, // Cần join để lấy tên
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