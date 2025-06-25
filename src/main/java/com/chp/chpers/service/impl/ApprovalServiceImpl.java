package com.chp.chpers.service.impl;

import com.chp.chpers.common.constant.ApprovalStatusEnum;
import com.chp.chpers.common.constant.ErrorEnum;
import com.chp.chpers.common.event.ApprovalExecutedEvent;
import com.chp.chpers.common.exception.APIException;
import com.chp.chpers.dto.ApprovalDTO;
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
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import java.time.LocalDateTime;
import java.util.Collections; // Thêm import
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
    private final ApplicationEventPublisher eventPublisher;

    @Override
    public PaginatedResponse<ApprovalDTO.ApprovalRequestListItem> getPendingRequestsForCurrentUser(Pageable pageable) {
        Integer currentUserId = CommonUtils.getCurrentUserId();
        UserEntity currentUser = userRepo.findById(currentUserId)
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Current user not found in database."));
        Set<Integer> currentUserRoleIds = currentUser.getRoles().stream().map(RoleEntity::getId).collect(Collectors.toSet());

        Pageable pageableWithSort;
        if (pageable.getSort().isUnsorted()) {
            pageableWithSort = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), Sort.by(Sort.Direction.DESC, "id"));
        } else {
            pageableWithSort = pageable;
        }
        // ------------------------------------

        Page<ApprovalRequestEntity> page = approvalRepo.findPendingRequestsForUser(
                currentUserId,
                currentUserRoleIds,
                ApprovalStatusEnum.PENDING.getCode(),
                pageableWithSort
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
        // 1. Phát ra sự kiện, các listener tương ứng sẽ bắt và xử lý
        eventPublisher.publishEvent(new ApprovalExecutedEvent(this, request));

        // 2. Cập nhật trạng thái của yêu cầu phê duyệt
        request.setStatus(ApprovalStatusEnum.APPROVED.getCode());
        request.setProcessedById(CommonUtils.getCurrentUserId());
        request.setProcessedByUsername(CommonUtils.getCurrentUserName());
        request.setProcessedAt(LocalDateTime.now());
        addHistoryEntry(request, "Request approved and event published for execution.");
        approvalRepo.save(request);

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

    private ApprovalRequestEntity findAndCheckPermission(Long requestId) {
        ApprovalRequestEntity request = approvalRepo.findById(requestId)
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Approval request not found."));

        if (request.getStatus() != ApprovalStatusEnum.PENDING.getCode()) {
            throw new APIException(ErrorEnum.OPERATION_NOT_ALLOWED, "Request has already been processed.");
        }

        Integer currentUserId = CommonUtils.getCurrentUserId();
        UserEntity currentUser = userRepo.findById(currentUserId)
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Current user not found."));

        // ----- LOGIC KIỂM TRA QUYỀN MỚI -----
        boolean isDirectAssignee = Objects.equals(request.getAssigneeId(), currentUserId);

        // Kiểm tra xem có bất kỳ vai trò nào của user hiện tại nằm trong danh sách vai trò được gán của yêu cầu không
        boolean isInAssignedRole = !Collections.disjoint(
                currentUser.getRoles(),
                request.getAssigneeRoles()
        );
        // ------------------------------------

        if (!isDirectAssignee && !isInAssignedRole) {
            throw new APIException(ErrorEnum.ACCESS_DENIED, "You are not assigned to process this request.");
        }

        return request;
    }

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

    private ApprovalDTO.ApprovalRequestDetail toDetailDto(ApprovalRequestEntity entity) {
        if (entity == null) {
            return null;
        }

        String assigneeUsername = (entity.getAssigneeId() != null)
                ? userRepo.findById(entity.getAssigneeId()).map(UserEntity::getUsername).orElse(null)
                : null;

        // Lấy danh sách tên các role được gán
        Set<String> assigneeRoleNames = entity.getAssigneeRoles().stream()
                .map(RoleEntity::getName)
                .collect(Collectors.toSet());

        return new ApprovalDTO.ApprovalRequestDetail(
                entity.getId(),
                entity.getRequestType(),
                entity.getDescription(),
                entity.getStatus(),
                entity.getRequesterUsername(),
                entity.getCreatedAt(),
                entity.getAssigneeId(),
                assigneeUsername,
                assigneeRoleNames, // Trả về danh sách tên
                entity.getProcessedByUsername(),
                entity.getProcessedAt(),
                entity.getNotes(),
                entity.getPayload(),
                entity.getHistory()
        );
    }

    @Override
    public PaginatedResponse<ApprovalDTO.ApprovalRequestListItem> getRequestsByRequester(Integer requesterId, Integer status, Pageable pageable) {
        Specification<ApprovalRequestEntity> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("requesterId"), requesterId));
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        Page<ApprovalRequestEntity> page = approvalRepo.findAll(spec, pageable);

        return new PaginatedResponse<>(
                page.getContent().stream().map(this::toListItemDto).collect(Collectors.toList()),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages()
        );
    }

    @Override
    @Transactional
    public void cancelRequest(Long requestId, Integer currentUserId) {
        ApprovalRequestEntity request = approvalRepo.findById(requestId)
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Approval request not found."));

        // 1. Kiểm tra quyền sở hữu
        if (!Objects.equals(request.getRequesterId(), currentUserId)) {
            throw new APIException(ErrorEnum.ACCESS_DENIED, "You are not the owner of this request.");
        }

        // 2. Chỉ cho phép hủy yêu cầu đang chờ
        if (request.getStatus() != ApprovalStatusEnum.PENDING.getCode()) {
            throw new APIException(ErrorEnum.OPERATION_NOT_ALLOWED, "Only PENDING requests can be canceled.");
        }

        // 3. Cập nhật trạng thái và lưu lại
        request.setStatus(ApprovalStatusEnum.CANCELED.getCode());
        request.setProcessedAt(LocalDateTime.now());
        // Ghi chú người xử lý là chính người gửi
        request.setProcessedById(currentUserId);
        request.setProcessedByUsername(CommonUtils.getCurrentUserName());
        addHistoryEntry(request, "Request canceled by requester.");
        approvalRepo.save(request);
    }

    @Override
    public PaginatedResponse<ApprovalDTO.ApprovalRequestListItem> getAllRequests(Map<String, String> filters, Pageable pageable) {
        Specification<ApprovalRequestEntity> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            filters.forEach((key, value) -> {
                if (value == null || value.trim().isEmpty()) return;
                switch (key) {
                    case "status":
                        predicates.add(cb.equal(root.get("status"), Integer.parseInt(value)));
                        break;
                    case "requestType":
                        predicates.add(cb.like(cb.lower(root.get("requestType")), "%" + value.toLowerCase() + "%"));
                        break;
                    case "requesterId":
                        predicates.add(cb.equal(root.get("requesterId"), Integer.parseInt(value)));
                        break;
                }
            });
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        Page<ApprovalRequestEntity> page = approvalRepo.findAll(spec, pageable);
        return new PaginatedResponse<>(
                page.getContent().stream().map(this::toListItemDto).collect(Collectors.toList()),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages()
        );
    }
}