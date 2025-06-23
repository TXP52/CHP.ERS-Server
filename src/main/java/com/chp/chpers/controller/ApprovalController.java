package com.chp.chpers.controller;

import com.chp.chpers.common.dto.APIResponse;
import com.chp.chpers.dto.ApprovalDTO;
import com.chp.chpers.model.PaginatedResponse;
import com.chp.chpers.service.ApprovalService; // <-- THAY ĐỔI Ở ĐÂY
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

@RestController
@RequestMapping("/api/approvals")
@RequiredArgsConstructor
@Tag(name = "Quản lý Phê duyệt", description = "APIs cho luồng phê duyệt")
public class ApprovalController {

    private final ApprovalService approvalService; // <-- THAY ĐỔI Ở ĐÂY: Inject interface

    @GetMapping("/pending")
    @Operation(summary = "Lấy danh sách các yêu cầu đang chờ tôi duyệt")
    @PreAuthorize("@perm.check('APPROVAL_REQUEST', T(com.chp.chpers.common.constant.OpEnum).READ)")
    public ResponseEntity<APIResponse<PaginatedResponse<ApprovalDTO.ApprovalRequestListItem>>> getMyPendingRequests(
            @PageableDefault(sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        PaginatedResponse<ApprovalDTO.ApprovalRequestListItem> response = approvalService.getPendingRequestsForCurrentUser(pageable);
        return APIResponse.build(response);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Lấy chi tiết một yêu cầu phê duyệt")
    @PreAuthorize("@perm.check('APPROVAL_REQUEST', T(com.chp.chpers.common.constant.OpEnum).READ)")
    public ResponseEntity<APIResponse<ApprovalDTO.ApprovalRequestDetail>> getRequestDetail(@PathVariable Long id) {
        ApprovalDTO.ApprovalRequestDetail detail = approvalService.getRequestDetail(id);
        return APIResponse.build(detail);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Người gửi cập nhật lại yêu cầu đang chờ")
    @PreAuthorize("@perm.check('APPROVAL_REQUEST', T(com.chp.chpers.common.constant.OpEnum).UPDATE)")
    public ResponseEntity<APIResponse<String>> updateRequest(
            @PathVariable Long id,
            @Valid @RequestBody ApprovalDTO.UpdateRequest updateDto) {
        approvalService.updateRequest(id, updateDto);
        return APIResponse.build("Yêu cầu đã được cập nhật thành công.");
    }

    @PostMapping("/{id}/approve")
    @Operation(summary = "Phê duyệt một yêu cầu")
    @PreAuthorize("@perm.check('APPROVAL_REQUEST', T(com.chp.chpers.common.constant.OpEnum).APPROVE)")
    public ResponseEntity<APIResponse<String>> approveRequest(@PathVariable Long id) {
        approvalService.approveRequest(id);
        return APIResponse.build("Yêu cầu đã được phê duyệt và thực thi thành công.");
    }

    @PostMapping("/{id}/reject")
    @Operation(summary = "Từ chối một yêu cầu")
    @PreAuthorize("@perm.check('APPROVAL_REQUEST', T(com.chp.chpers.common.constant.OpEnum).APPROVE)")
    public ResponseEntity<APIResponse<String>> rejectRequest(
            @PathVariable Long id,
            @Valid @RequestBody ApprovalDTO.RejectionRequest rejectionDto) {
        approvalService.rejectRequest(id, rejectionDto);
        return APIResponse.build("Yêu cầu đã được từ chối.");
    }
}