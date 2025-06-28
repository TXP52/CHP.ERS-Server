package com.chp.chpers.service;

import com.chp.chpers.dto.ApprovalDTO;
import com.chp.chpers.model.PaginatedResponse;
import org.springframework.data.domain.Pageable;
import java.util.Map; // Thêm import

public interface ApprovalService {

    /**
     * Lấy danh sách các yêu cầu đang chờ xử lý mà người dùng hiện tại có quyền xem.
     */
    PaginatedResponse<ApprovalDTO.ApprovalRequestListItem> getPendingRequestsForCurrentUser(Pageable pageable);

    /**
     * Lấy thông tin chi tiết của một yêu cầu phê duyệt.
     */
    ApprovalDTO.ApprovalRequestDetail getRequestDetail(Long requestId);

    /**
     * Người gửi cập nhật lại yêu cầu đang chờ duyệt.
     */
    void updateRequest(Long requestId, ApprovalDTO.UpdateRequest updateDto);

    /**
     * Phê duyệt một yêu cầu. Hành động nghiệp vụ gốc sẽ được thực thi.
     */
    void approveRequest(Long requestId);

    /**
     * Từ chối một yêu cầu.
     */
    void rejectRequest(Long requestId, ApprovalDTO.RejectionRequest rejectionDto);

    // --- CÁC API MỚI ---

    /**
     * Lấy danh sách các yêu cầu do một người dùng cụ thể đã gửi, có thể lọc theo trạng thái.
     * @param requesterId ID của người gửi yêu cầu.
     * @param status Trạng thái cần lọc (có thể null để lấy tất cả).
     * @param pageable Thông tin phân trang.
     * @return Một trang các yêu cầu.
     */
    PaginatedResponse<ApprovalDTO.ApprovalRequestListItem> getRequestsByRequester(Integer requesterId, Integer status, Pageable pageable);

    /**
     * Người gửi hủy một yêu cầu đang chờ xử lý của chính họ.
     * @param requestId ID của yêu cầu cần hủy.
     * @param currentUserId ID của người dùng đang thực hiện hành động (để xác thực quyền).
     */
    void cancelRequest(Long requestId, Integer currentUserId);

    /**
     * (Admin) Lấy tất cả các yêu cầu trong hệ thống với bộ lọc động.
     * @param filters Map chứa các bộ lọc (vd: "status", "requestType").
     * @param pageable Thông tin phân trang.
     * @return Một trang các yêu cầu.
     */
    PaginatedResponse<ApprovalDTO.ApprovalRequestListItem> getAllRequests(Map<String, String> filters, Pageable pageable);
}