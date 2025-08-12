// chp-cdc/chp-ers.server/CHP-CDC-CHP-ERS.Server-247c2deb06ad52226cef50be989619b3bf3b1415/src/main/java/com/chp/chpers/controller/ApprovalController.java
package com.chp.chpers.controller;

import com.chp.chpers.common.dto.APIResponse;
import com.chp.chpers.config.security.authz.annotations.resources.ApprovalPermissions; // Import mới
import com.chp.chpers.dto.ApprovalDTO;
import com.chp.chpers.model.PaginatedResponse;
import com.chp.chpers.service.ApprovalService;
import com.chp.chpers.util.CommonUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/approvals")
@RequiredArgsConstructor
@Tag(name = "Quản lý Phê duyệt", description = "APIs cho luồng phê duyệt")
public class ApprovalController {

    private final ApprovalService approvalService;

    @GetMapping("/pending")
    @Operation(summary = "Lấy danh sách các yêu cầu đang chờ tôi duyệt")
    public ResponseEntity<APIResponse<PaginatedResponse<ApprovalDTO.ApprovalRequestListItem>>> getMyPendingRequests(
            @Valid ApprovalDTO.MyPendingApprovalsFilter filter) {

        PaginatedResponse<ApprovalDTO.ApprovalRequestListItem> response =
                approvalService.getPendingRequestsForCurrentUser(filter);
        return APIResponse.build(response);
    }

    @GetMapping("/my-requests")
    @Operation(summary = "Lấy danh sách các yêu cầu do tôi đã gửi")
    public ResponseEntity<APIResponse<PaginatedResponse<ApprovalDTO.ApprovalRequestListItem>>> getMySubmittedRequests(
            @Valid ApprovalDTO.MySubmittedApprovalsFilter filter) {

        PaginatedResponse<ApprovalDTO.ApprovalRequestListItem> response =
                approvalService.getRequestsByRequester(filter);
        return APIResponse.build(response);
    }

    @GetMapping("/my-processed-requests")
    @Operation(summary = "Lấy danh sách các yêu cầu tôi đã xử lý (phê duyệt/từ chối)")
    public ResponseEntity<APIResponse<PaginatedResponse<ApprovalDTO.ApprovalRequestListItem>>> getMyProcessedRequests(
            @Valid ApprovalDTO.MyProcessedRequestsFilter filter) {
        PaginatedResponse<ApprovalDTO.ApprovalRequestListItem> response =
                approvalService.getMyProcessedRequests(filter);
        return APIResponse.build(response);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Lấy chi tiết một yêu cầu phê duyệt")
    public ResponseEntity<APIResponse<ApprovalDTO.ApprovalRequestDetail>> getRequestDetail(@PathVariable Long id) {
        ApprovalDTO.ApprovalRequestDetail detail = approvalService.getRequestDetail(id);
        return APIResponse.build(detail);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Người gửi cập nhật lại yêu cầu đang chờ")
    public ResponseEntity<APIResponse<String>> updateRequest(
            @PathVariable Long id,
            @Valid @RequestBody ApprovalDTO.UpdateRequest updateDto) {
        // Logic kiểm tra người gửi đã có trong service, không cần gán quyền ở đây
        approvalService.updateRequest(id, updateDto);
        return APIResponse.build("Yêu cầu đã được cập nhật thành công.");
    }

    @PostMapping("/{id}/approve")
    @Operation(summary = "Phê duyệt một yêu cầu")
    public ResponseEntity<APIResponse<String>> approveRequest(@PathVariable Long id) {
        approvalService.approveRequest(id);
        return APIResponse.build("Yêu cầu đã được phê duyệt và thực thi thành công.");
    }

    @PostMapping("/{id}/reject")
    public ResponseEntity<APIResponse<String>> rejectRequest(
            @PathVariable Long id,
            @Valid @RequestBody ApprovalDTO.RejectionRequest rejectionDto) {
        approvalService.rejectRequest(id, rejectionDto);
        return APIResponse.build("Yêu cầu đã được từ chối.");
    }

    @PostMapping("/{id}/cancel")
    @Operation(summary = "Người gửi hủy một yêu cầu đang chờ của chính mình")
    public ResponseEntity<APIResponse<String>> cancelRequest(@PathVariable Long id) {
        // Logic kiểm tra người gửi đã có trong service
        approvalService.cancelRequest(id, CommonUtils.getCurrentUserId());
        return APIResponse.build("Yêu cầu đã được hủy thành công.");
    }

    @PostMapping("/search")
    @Operation(summary = "Lọc, tìm kiếm và phân trang danh sách yêu cầu (cho admin)")
    @ApprovalPermissions.CanRead
    public ResponseEntity<APIResponse<PaginatedResponse<ApprovalDTO.ApprovalRequestListItem>>> searchAllRequests(
            @RequestBody @Valid ApprovalDTO.ApprovalFilterRequest filter) {
        PaginatedResponse<ApprovalDTO.ApprovalRequestListItem> response =
                approvalService.searchAllRequests(filter);
        return APIResponse.build(response);
    }

    @GetMapping("/my-submitted-requests/project")
    @Operation(summary = "Lấy danh sách yêu cầu phê duyệt của tôi trong một dự án cụ thể")
    public ResponseEntity<APIResponse<ApprovalDTO.MySubmittedRequestsByProjectResponse>> getMySubmittedRequestsByProject(
            @Valid @ModelAttribute ApprovalDTO.MySubmittedRequestsByProjectFilter filter) {
        ApprovalDTO.MySubmittedRequestsByProjectResponse response = approvalService.getMySubmittedRequestsByProject(filter);
        return APIResponse.build(response);
    }

    @GetMapping("/my-approvals/project")
    @Operation(summary = "Lấy danh sách các yêu cầu đang chờ tôi duyệt trong một dự án (có thể lọc theo trạng thái)")
    public ResponseEntity<APIResponse<ApprovalDTO.MyApprovalsByProjectResponse>> getApprovalsForMeByProject(
            @Valid @ModelAttribute ApprovalDTO.MyApprovalsByProjectFilter filter) {
        ApprovalDTO.MyApprovalsByProjectResponse response = approvalService.getApprovalsForMeByProject(filter);
        return APIResponse.build(response);
    }

    @PostMapping("/process-verification")
    @Operation(summary = "Phê duyệt hoặc từ chối một yêu cầu xác minh theo thông tin thực thể")
    public ResponseEntity<APIResponse<String>> processVerificationRequest(
            @Valid @RequestBody ApprovalDTO.ProcessVerificationRequest request) {
        approvalService.processVerificationRequest(request);
        String message = Boolean.TRUE.equals(request.isApproved()) ? "Yêu cầu đã được phê duyệt thành công." : "Yêu cầu đã được từ chối.";
        return APIResponse.build(message);
    }
}