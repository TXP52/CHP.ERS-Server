package com.chp.chpers.dto;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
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
            LocalDateTime createdAt,
            String reason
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

    public record ApprovalFilterRequest(
            // --- Tiêu chí lọc chính ---
            Integer status,
            String requestType,
            Integer requesterId,
            Integer assigneeId,      // Lọc theo người duyệt được gán
            Integer assigneeRoleId,  // Lọc theo vai trò được gán
            String description,      // Tìm kiếm tự do trong mô tả

            // --- Lọc theo khoảng thời gian ---
            LocalDate createdAtFrom, // Yêu cầu tạo từ ngày
            LocalDate createdAtTo,   // Yêu cầu tạo đến ngày

            // --- Thông tin phân trang & sắp xếp ---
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

    /**
     * DTO để lọc danh sách "Yêu cầu chờ tôi duyệt".
     */
    public record MyPendingApprovalsFilter(
            String requestType, // Lọc theo loại (DEPARTMENT, PROJECT,...)
            String searchTerm,  // Tìm kiếm theo tên người gửi hoặc mô tả

            // Phân trang & Sắp xếp
            Integer page,
            Integer size,
            String sortBy,
            String sortDir
    ) {
        /**
         * Trả về trang yêu cầu, hoặc 0 (trang đầu tiên) nếu không được cung cấp.
         */
        public Integer page() {
            return (page == null || page < 0) ? 0 : page;
        }

        /**
         * Trả về kích thước trang, hoặc 10 nếu không được cung cấp.
         */
        public Integer size() {
            return (size == null || size <= 0) ? 10 : size;
        }

        /**
         * Trả về trường để sắp xếp, hoặc "createdAt" nếu không được cung cấp.
         */
        public String sortBy() {
            return (sortBy == null || sortBy.isBlank()) ? "createdAt" : sortBy;
        }

        /**
         * Trả về hướng sắp xếp, hoặc "desc" (mới nhất lên đầu) nếu không được cung cấp.
         */
        public String sortDir() {
            return (sortDir == null || sortDir.isBlank()) ? "desc" : sortDir;
        }
    }

    /**
     * DTO để lọc danh sách "Yêu cầu do tôi gửi".
     */
    public record MySubmittedApprovalsFilter(
            Integer status,     // Lọc theo trạng thái
            String requestType, // Lọc theo loại
            String searchTerm,  // Tìm kiếm theo mô tả

            // Phân trang & Sắp xếp
            Integer page,
            Integer size,
            String sortBy,
            String sortDir
    ) {
        /**
         * Trả về trang yêu cầu, hoặc 0 (trang đầu tiên) nếu không được cung cấp.
         */
        public Integer page() {
            return (page == null || page < 0) ? 0 : page;
        }

        /**
         * Trả về kích thước trang, hoặc 10 nếu không được cung cấp.
         */
        public Integer size() {
            return (size == null || size <= 0) ? 10 : size;
        }

        /**
         * Trả về trường để sắp xếp, hoặc "createdAt" nếu không được cung cấp.
         */
        public String sortBy() {
            return (sortBy == null || sortBy.isBlank()) ? "createdAt" : sortBy;
        }

        /**
         * Trả về hướng sắp xếp, hoặc "desc" (mới nhất lên đầu) nếu không được cung cấp.
         */
        public String sortDir() {
            return (sortDir == null || sortDir.isBlank()) ? "desc" : sortDir;
        }
    }

    /**
     * DTO để lọc danh sách các yêu cầu đã được tôi xử lý (phê duyệt/từ chối).
     */
    public record MyProcessedRequestsFilter(
            Integer status,     // Lọc theo trạng thái (APPROVED, REJECTED)
            String requestType, // Lọc theo loại
            String searchTerm,  // Tìm kiếm theo mô tả

            // Phân trang & Sắp xếp
            Integer page,
            Integer size,
            String sortBy,
            String sortDir
    ) {
        public Integer page() { return (page == null || page < 0) ? 0 : page; }
        public Integer size() { return (size == null || size <= 0) ? 10 : size; }
        public String sortBy() { return (sortBy == null || sortBy.isBlank()) ? "processedAt" : sortBy; }
        public String sortDir() { return (sortDir == null || sortDir.isBlank()) ? "desc" : sortDir; }
    }

    /**
     * DTO để lọc danh sách "Yêu cầu phê duyệt của tôi trong dự án".
     * Dùng để lấy các yêu cầu phê duyệt liên quan đến một dự án cụ thể.
     */
    public record MySubmittedRequestsByProjectFilter(
            @NotNull Integer projectId,
            Integer status,
            String requestType,
            String searchTerm,
            Integer page,
            Integer size,
            String sortBy,
            String sortDir
    ) {
    }

    /**
     * DTO để trả về danh sách các yêu cầu phê duyệt trong dự án.
     * Dùng để hiển thị danh sách các yêu cầu phê duyệt liên quan đến một dự án cụ thể.
     */
    public record MySubmittedRequestsByProjectResponse(
            List<ApprovalTaskRequestListItem> requests,
            long pendingCount,
            int currentPage,
            int totalPages,
            long totalItems,
            int pageSize
    ) {}

    /**
     * DTO để lọc danh sách "Yêu cầu liên quan đến tôi (với vai trò người duyệt)" trong một dự án.
     */
    public record MyApprovalsByProjectFilter(
            @NotNull Integer projectId,
            Integer status,
            String requestType,
            String searchTerm,
            Integer page,
            Integer size,
            String sortBy,
            String sortDir
    ) {
    }

    /**
     * DTO để trả về danh sách các yêu cầu liên quan đến người duyệt trong dự án.
     */
    public record MyApprovalsByProjectResponse(
            List<ApprovalTaskRequestListItem> requests,
            long pendingCount,
            int currentPage,
            int totalPages,
            long totalItems,
            int pageSize
    ) {}

    /**
     * DTO để hiển thị danh sách các yêu cầu phê duyệt công việc.
     * Dùng trong trang "Yêu cầu chờ tôi duyệt".
     */
    public record ApprovalTaskRequestListItem(
            Long id,
            String requestType,
            String description,
            Integer status,
            String requesterUsername,
            LocalDateTime createdAt,
            LocalDateTime processedAt,
            String reason,
            Integer taskId
    ) {}

    /**
     * DTO dùng để phê duyệt hoặc từ chối một yêu cầu XÁC MINH
     * dựa trên thông tin của thực thể gốc thay vì ID của yêu cầu.
     */
    public record ProcessVerificationRequest(
            @NotBlank(message = "Loại yêu cầu không được để trống")
            String requestType, // e.g., "VERIFY_WORK_EXPERIENCE"

            @NotNull(message = "ID người yêu cầu không được để trống")
            Integer requesterId,

            @NotNull(message = "ID thực thể không được để trống")
            Integer entityId,

            @NotNull(message = "Trạng thái phê duyệt không được để trống")
            Boolean isApproved,

            // Lý do từ chối, chỉ bắt buộc khi isApproved = false
            String reason
    ) {}
}