// chp-cdc/chp-ers.server/CHP-CDC-CHP-ERS.Server-247c2deb06ad52226cef50be989619b3bf3b1415/src/main/java/com/chp/chpers/service/ApprovalService.java
package com.chp.chpers.service;

import com.chp.chpers.dto.ApprovalDTO;
import com.chp.chpers.model.PaginatedResponse;
import org.springframework.data.domain.Pageable;
import java.util.Map; // Thêm import

public interface ApprovalService {

    PaginatedResponse<ApprovalDTO.ApprovalRequestListItem> getPendingRequestsForCurrentUser(
            ApprovalDTO.MyPendingApprovalsFilter filter
    );

    PaginatedResponse<ApprovalDTO.ApprovalRequestListItem> getRequestsByRequester(
            ApprovalDTO.MySubmittedApprovalsFilter filter
    );

    PaginatedResponse<ApprovalDTO.ApprovalRequestListItem> getMyProcessedRequests(
            ApprovalDTO.MyProcessedRequestsFilter filter
    );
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

    /**
     * Người gửi hủy một yêu cầu đang chờ xử lý của chính họ.
     * @param requestId ID của yêu cầu cần hủy.
     * @param currentUserId ID của người dùng đang thực hiện hành động (để xác thực quyền).
     */
    void cancelRequest(Long requestId, Integer currentUserId);

    /**
     * (Admin) Lấy tất cả các yêu cầu trong hệ thống với bộ lọc động.
     * @param filter DTO chứa các tiêu chí lọc.
     * @return Một trang các yêu cầu.
     */
    PaginatedResponse<ApprovalDTO.ApprovalRequestListItem> searchAllRequests(ApprovalDTO.ApprovalFilterRequest filter);

    /**
     * Người đăng nhập lấy danh sách các yêu cầu phê duyệt của họ theo dự án.
     * @param filter DTO chứa các tiêu chí lọc theo dự án, bao gồm ID dự án, trạng thái yêu cầu, v.v.
     * @return Danh sách các yêu cầu phê duyệt của người dùng theo dự án.
     */
    ApprovalDTO.MySubmittedRequestsByProjectResponse getMySubmittedRequestsByProject(ApprovalDTO.MySubmittedRequestsByProjectFilter filter);

    /**
     * Người đăng nhập lấy danh sách các yêu cầu phê duyệt đang chờ họ xử lý theo dự án.
     * @param filter DTO chứa các tiêu chí lọc theo dự án, bao gồm ID dự án, trạng thái yêu cầu, v.v.
     * @return Danh sách các yêu cầu phê duyệt đang chờ xử lý của người dùng theo dự án.
     */
    ApprovalDTO.MyApprovalsByProjectResponse getApprovalsForMeByProject(ApprovalDTO.MyApprovalsByProjectFilter filter);

    void processVerificationRequest(ApprovalDTO.ProcessVerificationRequest request);

}