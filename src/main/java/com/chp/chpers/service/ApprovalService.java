// File: src/main/java/com/chp/chpers/service/ApprovalService.java
package com.chp.chpers.service;

import com.chp.chpers.dto.ApprovalDTO;
import com.chp.chpers.model.PaginatedResponse;
import org.springframework.data.domain.Pageable;

public interface ApprovalService {

    /**
     * Lấy danh sách các yêu cầu đang chờ xử lý mà người dùng hiện tại có quyền xem.
     * @param pageable Thông tin phân trang.
     * @return Một trang các yêu cầu phê duyệt.
     */
    PaginatedResponse<ApprovalDTO.ApprovalRequestListItem> getPendingRequestsForCurrentUser(Pageable pageable);

    /**
     * Lấy thông tin chi tiết của một yêu cầu phê duyệt.
     * @param requestId ID của yêu cầu.
     * @return DTO chi tiết của yêu cầu.
     */
    ApprovalDTO.ApprovalRequestDetail getRequestDetail(Long requestId);

    /**
     * Người gửi cập nhật lại yêu cầu đang chờ duyệt.
     * @param requestId ID của yêu cầu.
     * @param updateDto DTO chứa thông tin cập nhật.
     */
    void updateRequest(Long requestId, ApprovalDTO.UpdateRequest updateDto);

    /**
     * Phê duyệt một yêu cầu. Hành động nghiệp vụ gốc sẽ được thực thi.
     * @param requestId ID của yêu cầu cần phê duyệt.
     */
    void approveRequest(Long requestId);

    /**
     * Từ chối một yêu cầu.
     * @param requestId ID của yêu cầu cần từ chối.
     * @param rejectionDto DTO chứa lý do từ chối.
     */
    void rejectRequest(Long requestId, ApprovalDTO.RejectionRequest rejectionDto);
}