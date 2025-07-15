package com.chp.chpers.controller;

import com.chp.chpers.common.dto.APIResponse;
import com.chp.chpers.config.security.authz.annotations.resources.ApprovalPermissions;
import com.chp.chpers.dto.ApprovalDTO;
import com.chp.chpers.model.PaginatedResponse;
import com.chp.chpers.service.ApprovalService;
import com.chp.chpers.util.CommonUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/approvals")
@RequiredArgsConstructor
@Tag(name = "Quản lý Phê duyệt", description = "APIs cho luồng phê duyệt")
public class ApprovalController {

    private final ApprovalService approvalService;

    @GetMapping("/pending")
    @Operation(summary = "Lấy danh sách các yêu cầu đang chờ tôi duyệt (có lọc và sắp xếp)")
    public ResponseEntity<APIResponse<PaginatedResponse<ApprovalDTO.ApprovalRequestListItem>>> getMyPendingRequests(
            @Valid ApprovalDTO.MyPendingApprovalsFilter filter) {

        PaginatedResponse<ApprovalDTO.ApprovalRequestListItem> response =
                approvalService.getPendingRequestsForCurrentUser(filter);
        return APIResponse.build(response);
    }

    @GetMapping("/my-requests")
    @Operation(summary = "Lấy danh sách các yêu cầu do tôi đã gửi (có lọc và sắp xếp)")
    public ResponseEntity<APIResponse<PaginatedResponse<ApprovalDTO.ApprovalRequestListItem>>> getMySubmittedRequests(
            @Valid ApprovalDTO.MySubmittedApprovalsFilter filter) {

        PaginatedResponse<ApprovalDTO.ApprovalRequestListItem> response =
                approvalService.getRequestsByRequester(filter);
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
    @Operation(summary = "Từ chối một yêu cầu")
    public ResponseEntity<APIResponse<String>> rejectRequest(
            @PathVariable Long id,
            @Valid @RequestBody ApprovalDTO.RejectionRequest rejectionDto) {
        approvalService.rejectRequest(id, rejectionDto);
        return APIResponse.build("Yêu cầu đã được từ chối.");
    }

    @PostMapping("/{id}/cancel")
    @Operation(summary = "Người gửi hủy một yêu cầu đang chờ của chính mình")
    public ResponseEntity<APIResponse<String>> cancelRequest(@PathVariable Long id) {
        approvalService.cancelRequest(id, CommonUtils.getCurrentUserId());
        return APIResponse.build("Yêu cầu đã được hủy thành công.");
    }

    @PostMapping("/search")
    @Operation(summary = "Lọc, tìm kiếm và phân trang danh sách yêu cầu (cho admin)")
    public ResponseEntity<APIResponse<PaginatedResponse<ApprovalDTO.ApprovalRequestListItem>>> searchAllRequests(
            @RequestBody @Valid ApprovalDTO.ApprovalFilterRequest filter) {
        PaginatedResponse<ApprovalDTO.ApprovalRequestListItem> response =
                approvalService.searchAllRequests(filter);
        return APIResponse.build(response);
    }
}