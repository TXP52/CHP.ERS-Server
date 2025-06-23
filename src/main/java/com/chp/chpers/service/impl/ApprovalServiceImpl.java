package com.chp.chpers.service.impl;

import com.chp.chpers.common.constant.ApprovalStatusEnum;
import com.chp.chpers.common.constant.ErrorEnum;
import com.chp.chpers.common.exception.APIException;
import com.chp.chpers.config.approval.ApprovalContext;
import com.chp.chpers.dto.ApprovalDTO;
import com.chp.chpers.dto.ContractsDTO;
import com.chp.chpers.dto.DepartmentDTO;
import com.chp.chpers.dto.ProjectDTO;
import com.chp.chpers.entity.*;
import com.chp.chpers.model.PaginatedResponse;
import com.chp.chpers.repository.*;
import com.chp.chpers.service.*;
import com.chp.chpers.util.CommonUtils;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class ApprovalServiceImpl implements ApprovalService {

    private final ApprovalRequestRepository approvalRepo;
    private final UserRepository userRepo;
    private final RoleRepository roleRepo;
    private final ObjectMapper objectMapper;

    private final ProjectService projectService;
    private final ContractService contractService;

    private final DepartmentService departmentService;

    @Override
    public PaginatedResponse<ApprovalDTO.ApprovalRequestListItem> getPendingRequestsForCurrentUser(Pageable pageable) {
        Integer currentUserId = CommonUtils.getCurrentUserId();
        UserEntity currentUser = userRepo.findById(currentUserId)
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Current user not found in database."));
        Set<Integer> currentUserRoleIds = currentUser.getRoles().stream().map(RoleEntity::getId).collect(Collectors.toSet());

        Page<ApprovalRequestEntity> page = approvalRepo.findPendingRequestsForUser(
                currentUserId,
                currentUserRoleIds,
                ApprovalStatusEnum.PENDING.getCode(),
                pageable
        );

        return new PaginatedResponse<>(
                page.getContent().stream().map(this::toListItemDto).collect(Collectors.toList()),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages()
        );
    }

    @Override
    public ApprovalDTO.ApprovalRequestDetail getRequestDetail(Long requestId) {
        ApprovalRequestEntity request = approvalRepo.findById(requestId)
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Approval request not found."));
        // Thêm logic kiểm tra quyền xem chi tiết ở đây nếu cần
        return toDetailDto(request);
    }

    @Override
    @Transactional
    public void updateRequest(Long requestId, ApprovalDTO.UpdateRequest updateDto) {
        ApprovalRequestEntity request = approvalRepo.findById(requestId)
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Approval request not found."));

        if (!Objects.equals(request.getRequesterId(), CommonUtils.getCurrentUserId())) {
            throw new APIException(ErrorEnum.ACCESS_DENIED, "Only the requester can edit the request.");
        }
        if (request.getStatus() != ApprovalStatusEnum.PENDING.getCode()) {
            throw new APIException(ErrorEnum.OPERATION_NOT_ALLOWED, "Only PENDING requests can be edited.");
        }

        request.setPayload(updateDto.payload());
        if (updateDto.notes() != null) {
            request.setNotes(updateDto.notes());
        }
        request.setUpdatedAt(LocalDateTime.now());
        addHistoryEntry(request, "Request payload updated by requester.");
        approvalRepo.save(request);
    }


    @Override
    @Transactional
    public void approveRequest(Long requestId) {
        ApprovalRequestEntity request = findAndCheckPermission(requestId);

        ApprovalContext.start();
        try {
            Class<?> dtoClass = Class.forName(request.getPayloadClassName());
            Object dto = objectMapper.treeToValue(request.getPayload(), dtoClass);

            switch (request.getRequestType()) {
                case "CREATE_PROJECT":
                    projectService.createProject((ProjectDTO.CreateProjectRequest) dto);
                    break;
                case "CREATE_CONTRACT":
                    contractService.create((ContractsDTO.CreateContractRequest) dto, null);
                    break;

                // 2. THÊM CASE MỚI CHO VIỆC TẠO PHÒNG BAN
                case "CREATE_DEPARTMENT":
                    departmentService.createDepartment((DepartmentDTO.CreateDepartmentRequest) dto);
                    break;

                default:
                    throw new IllegalStateException("Unsupported request type for auto-execution: " + request.getRequestType());
            }

            request.setStatus(ApprovalStatusEnum.APPROVED.getCode());
            request.setProcessedById(CommonUtils.getCurrentUserId());
            request.setProcessedByUsername(CommonUtils.getCurrentUserName());
            request.setProcessedAt(LocalDateTime.now());
            addHistoryEntry(request, "Request approved");
            approvalRepo.save(request);

        } catch (Exception e) {
            log.error("Execution of approved request {} failed: {}", requestId, e.getMessage(), e);
            throw new APIException(ErrorEnum.INTERNAL_SERVER_ERROR, "Failed to execute approved action: " + e.getMessage());
        } finally {
            ApprovalContext.end();
        }
    }

    @Override
    @Transactional
    public void rejectRequest(Long requestId, ApprovalDTO.RejectionRequest rejectionDto) {
        ApprovalRequestEntity request = findAndCheckPermission(requestId);

        request.setStatus(ApprovalStatusEnum.REJECTED.getCode());
        request.setNotes(rejectionDto.reason());
        request.setProcessedById(CommonUtils.getCurrentUserId());
        request.setProcessedByUsername(CommonUtils.getCurrentUserName());
        request.setProcessedAt(LocalDateTime.now());
        addHistoryEntry(request, "Request rejected. Reason: " + rejectionDto.reason());
        approvalRepo.save(request);
    }

    /**
     * Tìm kiếm và kiểm tra quyền trên một yêu cầu.
     * @param requestId ID của yêu cầu.
     * @return ApprovalRequestEntity nếu hợp lệ.
     */
    private ApprovalRequestEntity findAndCheckPermission(Long requestId) {
        ApprovalRequestEntity request = approvalRepo.findById(requestId)
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Approval request not found."));

        if (request.getStatus() != ApprovalStatusEnum.PENDING.getCode()) {
            throw new APIException(ErrorEnum.OPERATION_NOT_ALLOWED, "Request has already been processed.");
        }

        Integer currentUserId = CommonUtils.getCurrentUserId();
        UserEntity currentUser = userRepo.findById(currentUserId)
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Current user not found."));
        Set<Integer> currentUserRoleIds = currentUser.getRoles().stream()
                .map(RoleEntity::getId)
                .collect(Collectors.toSet());

        boolean isDirectAssignee = Objects.equals(request.getAssigneeId(), currentUserId);
        boolean isInAssignedRole = request.getAssigneeRoleId() != null && currentUserRoleIds.contains(request.getAssigneeRoleId());

        if (!isDirectAssignee && !isInAssignedRole) {
            throw new APIException(ErrorEnum.ACCESS_DENIED, "You are not assigned to process this request.");
        }

        return request;
    }

    /**
     * Thêm một mục mới vào lịch sử của yêu cầu.
     * @param request Entity của yêu cầu.
     * @param action Mô tả hành động.
     */
    private void addHistoryEntry(ApprovalRequestEntity request, String action) {
        ObjectNode entry = objectMapper.createObjectNode();
        entry.put("action", action);
        entry.put("actor", CommonUtils.getCurrentUserName());
        entry.put("timestamp", LocalDateTime.now().toString());

        JsonNode historyNode = request.getHistory();
        if (historyNode == null || historyNode.isNull() || !historyNode.isArray()) {
            historyNode = objectMapper.createArrayNode();
        }
        ((ArrayNode) historyNode).add(entry);
        request.setHistory(historyNode);
    }

    /**
     * Chuyển đổi từ Entity sang DTO để hiển thị trong danh sách.
     * @param entity Entity gốc.
     * @return DTO cho danh sách.
     */
    private ApprovalDTO.ApprovalRequestListItem toListItemDto(ApprovalRequestEntity entity) {
        if (entity == null) {
            return null;
        }
        return new ApprovalDTO.ApprovalRequestListItem(
                entity.getId(),
                entity.getRequestType(),
                entity.getDescription(),
                entity.getStatus(),
                entity.getRequesterUsername(),
                entity.getCreatedAt()
        );
    }

    /**
     * Chuyển đổi từ Entity sang DTO chi tiết.
     * @param entity Entity gốc.
     * @return DTO chi tiết.
     */
    private ApprovalDTO.ApprovalRequestDetail toDetailDto(ApprovalRequestEntity entity) {
        if (entity == null) {
            return null;
        }

        // Lấy tên của người được gán (nếu có)
        String assigneeUsername = (entity.getAssigneeId() != null)
                ? userRepo.findById(entity.getAssigneeId()).map(UserEntity::getUsername).orElse(null)
                : null;

        // Lấy tên của vai trò được gán (nếu có)
        String assigneeRoleName = (entity.getAssigneeRoleId() != null)
                ? roleRepo.findById(entity.getAssigneeRoleId()).map(RoleEntity::getName).orElse(null)
                : null;

        return new ApprovalDTO.ApprovalRequestDetail(
                entity.getId(),
                entity.getRequestType(),
                entity.getDescription(),
                entity.getStatus(),
                entity.getRequesterUsername(),
                entity.getCreatedAt(),
                entity.getAssigneeId(),
                assigneeUsername,
                entity.getAssigneeRoleId(),
                assigneeRoleName,
                entity.getProcessedByUsername(),
                entity.getProcessedAt(),
                entity.getNotes(),
                entity.getPayload(),
                entity.getHistory()
        );
    }
}