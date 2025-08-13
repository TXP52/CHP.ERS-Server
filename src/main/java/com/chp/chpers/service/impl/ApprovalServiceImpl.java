// chp-cdc/chp-ers.server/CHP-CDC-CHP-ERS.Server-247c2deb06ad52226cef50be989619b3bf3b1415/src/main/java/com/chp/chpers/service/impl/ApprovalServiceImpl.java
package com.chp.chpers.service.impl;

import com.chp.chpers.common.constant.ApprovalStatusEnum;
import com.chp.chpers.common.constant.ErrorEnum;
import com.chp.chpers.common.event.approval.ApprovalExecutedEvent;
import com.chp.chpers.common.event.approval.ApprovalRejectedEvent;
import com.chp.chpers.common.event.approval.ApprovalCancelledEvent;
import com.chp.chpers.common.event.notification.ApprovalRequestCreatedEvent;
import com.chp.chpers.common.exception.APIException;
import com.chp.chpers.common.exception.ApprovalPendingException;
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
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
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
import jakarta.persistence.criteria.Predicate;

import java.time.LocalTime;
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
    @Transactional
    public void processVerificationRequest(ApprovalDTO.ProcessVerificationRequest request) {
        // 1. Kiểm tra logic đầu vào
        if (Boolean.FALSE.equals(request.isApproved()) && (request.reason() == null || request.reason().isBlank())) {
            throw new APIException(ErrorEnum.INVALID_INPUT, "Lý do từ chối là bắt buộc khi từ chối yêu cầu.");
        }

        // 2. Tìm yêu cầu phê duyệt tương ứng trong DB
        ApprovalRequestEntity approvalRequest = approvalRepo.findPendingVerificationRequest(
                request.requestType(),
                request.requesterId(),
                request.entityId()
        ).orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Không tìm thấy yêu cầu xác minh đang chờ xử lý phù hợp."));

        // 3. Gọi lại các hàm approve/reject đã có sẵn để tái sử dụng logic
        if (Boolean.TRUE.equals(request.isApproved())) {
            approveRequest(approvalRequest.getId());
        } else {
            rejectRequest(approvalRequest.getId(), new ApprovalDTO.RejectionRequest(request.reason()));
        }
    }

    @Override
    public PaginatedResponse<ApprovalDTO.ApprovalRequestListItem> getPendingRequestsForCurrentUser(ApprovalDTO.MyPendingApprovalsFilter filter) {
        Integer currentUserId = CommonUtils.getCurrentUserId();
        UserEntity currentUser = userRepo.findById(currentUserId)
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Current user not found."));
        Set<Integer> currentUserRoleIds = currentUser.getRoles().stream().map(RoleEntity::getId).collect(Collectors.toSet());

        Sort sort = Sort.by(Sort.Direction.fromString(filter.sortDir() != null ? filter.sortDir() : "desc"), filter.sortBy() != null ? filter.sortBy() : "createdAt");
        Pageable pageable = PageRequest.of(filter.page() != null ? filter.page() : 0, filter.size() != null ? filter.size() : 10, sort);

        Specification<ApprovalRequestEntity> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("status"), ApprovalStatusEnum.PENDING.getCode()));

            // Điều kiện join để lấy yêu cầu của user hoặc của role mà user thuộc về
            Join<ApprovalRequestEntity, RoleEntity> roleJoin = root.join("assigneeRoles", JoinType.LEFT);
            Predicate userIsAssignee = cb.equal(root.get("assigneeId"), currentUserId);
            Predicate userInRole = roleJoin.get("id").in(currentUserRoleIds);
            predicates.add(cb.or(userIsAssignee, userInRole));

            // Lọc theo loại yêu cầu
            if (filter.requestType() != null && !filter.requestType().isBlank()) {
                predicates.add(cb.equal(root.get("requestType"), filter.requestType()));
            }

            // Tìm kiếm theo tên người gửi hoặc mô tả
            if (filter.searchTerm() != null && !filter.searchTerm().isBlank()) {
                String likePattern = "%" + filter.searchTerm().toLowerCase() + "%";
                Predicate requesterPredicate = cb.like(cb.lower(root.get("requesterUsername")), likePattern);
                Predicate descriptionPredicate = cb.like(cb.lower(root.get("description")), likePattern);
                predicates.add(cb.or(requesterPredicate, descriptionPredicate));
            }
            query.distinct(true);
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
    public PaginatedResponse<ApprovalDTO.ApprovalTaskRequestListItem> getRequestsByRequester(ApprovalDTO.MySubmittedApprovalsFilter filter) {
        Integer currentUserId = CommonUtils.getCurrentUserId();

        Sort sort = Sort.by(Sort.Direction.fromString(filter.sortDir() != null ? filter.sortDir() : "desc"), filter.sortBy() != null ? filter.sortBy() : "createdAt");
        Pageable pageable = PageRequest.of(filter.page() != null ? filter.page() : 0, filter.size() != null ? filter.size() : 10, sort);

        Specification<ApprovalRequestEntity> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("requesterId"), currentUserId));

            if (filter.status() != null) {
                predicates.add(cb.equal(root.get("status"), filter.status()));
            }
            if (filter.requestType() != null && !filter.requestType().isBlank()) {
                predicates.add(cb.equal(root.get("requestType"), filter.requestType()));
            }
            if (filter.searchTerm() != null && !filter.searchTerm().isBlank()) {
                predicates.add(cb.like(cb.lower(root.get("description")), "%" + filter.searchTerm().toLowerCase() + "%"));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        Page<ApprovalRequestEntity> page = approvalRepo.findAll(spec, pageable);

        return new PaginatedResponse<>(
                page.getContent().stream().map(this::toTaskListItemDto).collect(Collectors.toList()),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages()
        );
    }

    @Override
    public PaginatedResponse<ApprovalDTO.ApprovalTaskRequestListItem> getMyProcessedRequests(ApprovalDTO.MyProcessedRequestsFilter filter) {
        Integer currentUserId = CommonUtils.getCurrentUserId();

        Sort sort = Sort.by(Sort.Direction.fromString(filter.sortDir()), filter.sortBy());
        Pageable pageable = PageRequest.of(filter.page(), filter.size(), sort);

        Specification<ApprovalRequestEntity> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            // Lọc theo người đã xử lý là user hiện tại
            predicates.add(cb.equal(root.get("processedById"), currentUserId));

            // Lọc theo trạng thái (có thể là APPROVED hoặc REJECTED)
            if (filter.status() != null) {
                predicates.add(cb.equal(root.get("status"), filter.status()));
            } else {
                // Mặc định lấy cả 2 nếu không chỉ định
                predicates.add(root.get("status").in(ApprovalStatusEnum.APPROVED.getCode(), ApprovalStatusEnum.REJECTED.getCode()));
            }

            if (filter.requestType() != null && !filter.requestType().isBlank()) {
                predicates.add(cb.equal(root.get("requestType"), filter.requestType()));
            }
            if (filter.searchTerm() != null && !filter.searchTerm().isBlank()) {
                predicates.add(cb.like(cb.lower(root.get("description")), "%" + filter.searchTerm().toLowerCase() + "%"));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        Page<ApprovalRequestEntity> page = approvalRepo.findAll(spec, pageable);

        return new PaginatedResponse<>(
                page.getContent().stream().map(this::toTaskListItemDto).collect(Collectors.toList()), // Sử dụng toTaskListItemDto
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

        eventPublisher.publishEvent(new ApprovalRejectedEvent(this, request));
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
                entity.getCreatedAt(),
                entity.getNotes()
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

        // Phát sự kiện hủy phê duyệt
        eventPublisher.publishEvent(new ApprovalCancelledEvent(this, request));

    }

    @Override
    public PaginatedResponse<ApprovalDTO.ApprovalRequestListItem> searchAllRequests(ApprovalDTO.ApprovalFilterRequest filter) {
        // 1. Tạo đối tượng Pageable từ DTO, có giá trị mặc định an toàn
        Sort sort = Sort.by(Sort.Direction.fromString(filter.getSortDir()), filter.getSortBy());
        Pageable pageable = PageRequest.of(filter.getPage(), filter.getSize(), sort);

        // 2. Xây dựng Specification động từ các tiêu chí lọc
        Specification<ApprovalRequestEntity> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            // Lọc theo trạng thái
            if (filter.status() != null) {
                predicates.add(cb.equal(root.get("status"), filter.status()));
            }

            // Lọc theo loại yêu cầu
            if (filter.requestType() != null && !filter.requestType().isBlank()) {
                predicates.add(cb.equal(root.get("requestType"), filter.requestType()));
            }

            // Lọc theo người tạo yêu cầu
            if (filter.requesterId() != null) {
                predicates.add(cb.equal(root.get("requesterId"), filter.requesterId()));
            }

            // Lọc theo người được gán duyệt trực tiếp
            if (filter.assigneeId() != null) {
                predicates.add(cb.equal(root.get("assigneeId"), filter.assigneeId()));
            }

            // Lọc theo vai trò được gán duyệt (cần JOIN)
            if (filter.assigneeRoleId() != null) {
                Join<ApprovalRequestEntity, RoleEntity> roleJoin = root.join("assigneeRoles", JoinType.INNER);
                predicates.add(cb.equal(roleJoin.get("id"), filter.assigneeRoleId()));
                query.distinct(true); // Cần distinct khi join với collection
            }

            // Tìm kiếm trong mô tả
            if (filter.description() != null && !filter.description().isBlank()) {
                predicates.add(cb.like(cb.lower(root.get("description")), "%" + filter.description().toLowerCase() + "%"));
            }

            // Lọc theo ngày tạo
            if (filter.createdAtFrom() != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("createdAt"), filter.createdAtFrom().atStartOfDay()));
            }
            if (filter.createdAtTo() != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("createdAt"), filter.createdAtTo().atTime(LocalTime.MAX)));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };

        // 3. Thực thi truy vấn
        Page<ApprovalRequestEntity> page = approvalRepo.findAll(spec, pageable);

        // 4. Chuyển đổi kết quả sang DTO và trả về
        return new PaginatedResponse<>(
                page.getContent().stream().map(this::toListItemDto).collect(Collectors.toList()),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages()
        );
    }

    @Override
    public ApprovalDTO.MySubmittedRequestsByProjectResponse getMySubmittedRequestsByProject(ApprovalDTO.MySubmittedRequestsByProjectFilter filter) {
        Integer currentUserId = CommonUtils.getCurrentUserId();
        if (currentUserId == null) {
            throw new APIException(ErrorEnum.UNAUTHORIZED, "Không thể xác thực người dùng.");
        }

        int page = (filter.page() == null || filter.page() < 0) ? 0 : filter.page();
        int size = (filter.size() == null || filter.size() <= 0) ? 10 : filter.size();
        String sortBy = (filter.sortBy() == null || filter.sortBy().isBlank()) ? "createdAt" : filter.sortBy();
        String sortDir = (filter.sortDir() == null || filter.sortDir().isBlank()) ? "desc" : filter.sortDir();

        String sortByField = sortBy;
        if ("createdAt".equalsIgnoreCase(sortByField)) {
            sortByField = "created_at";
        }
        Sort sort = Sort.by(Sort.Direction.fromString(sortDir), sortByField);
        Pageable pageable = PageRequest.of(page, size, sort);

        Page<ApprovalRequestEntity> pageResult = approvalRepo.findMyRequestsByProjectNative(
                currentUserId,
                filter.projectId(),
                filter.status(),
                filter.requestType(),
                filter.searchTerm(),
                pageable
        );

        long pendingCount = approvalRepo.countMyRequestsByProjectAndStatusNative(
                currentUserId,
                filter.projectId(),
                ApprovalStatusEnum.PENDING.getCode()
        );

        List<ApprovalDTO.ApprovalTaskRequestListItem> dtoList = pageResult.getContent().stream()
                .map(this::toTaskListItemDto)
                .collect(Collectors.toList());

        return new ApprovalDTO.MySubmittedRequestsByProjectResponse(dtoList, pendingCount, pageResult.getNumber(),pageResult.getTotalPages(),pageResult.getTotalElements(),pageResult.getSize());
    }

    @Override
    public ApprovalDTO.MyApprovalsByProjectResponse getApprovalsForMeByProject(ApprovalDTO.MyApprovalsByProjectFilter filter) {
        Integer currentUserId = CommonUtils.getCurrentUserId();
        UserEntity currentUser = userRepo.findById(currentUserId)
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Current user not found."));
        Set<Integer> currentUserRoleIds = currentUser.getRoles().stream().map(RoleEntity::getId).collect(Collectors.toSet());

        int page = (filter.page() == null || filter.page() < 0) ? 0 : filter.page();
        int size = (filter.size() == null || filter.size() <= 0) ? 10 : filter.size();
        String sortBy = (filter.sortBy() == null || filter.sortBy().isBlank()) ? "createdAt" : filter.sortBy();
        String sortDir = (filter.sortDir() == null || filter.sortDir().isBlank()) ? "desc" : filter.sortDir();

        String sortByField = sortBy;
        if ("createdAt".equalsIgnoreCase(sortByField)) {
            sortByField = "created_at";
        }
        Sort sort = Sort.by(Sort.Direction.fromString(sortDir), sortByField);
        Pageable pageable = PageRequest.of(page, size, sort);

        Page<ApprovalRequestEntity> pageResult = approvalRepo.findApprovalsForMeByProjectNative(
                currentUserId,
                currentUserRoleIds,
                filter.projectId(),
                filter.status(),
                filter.requestType(),
                filter.searchTerm(),
                pageable
        );

        long pendingCount = approvalRepo.countPendingRequestsForMeByProjectNative(
                currentUserId,
                currentUserRoleIds,
                filter.projectId()
        );

        List<ApprovalDTO.ApprovalTaskRequestListItem> dtoList = pageResult.getContent().stream()
                .map(this::toTaskListItemDto)
                .collect(Collectors.toList());

        return new ApprovalDTO.MyApprovalsByProjectResponse(
                dtoList,
                pendingCount,
                pageResult.getNumber(),
                pageResult.getTotalPages(),
                pageResult.getTotalElements(),
                pageResult.getSize()
        );
    }

    private ApprovalDTO.ApprovalTaskRequestListItem toTaskListItemDto(ApprovalRequestEntity entity) {
        if (entity == null) {
            return null;
        }

        Integer taskId = null;
        if ("TASK".equals(entity.getRequestType())) {
            JsonNode payload = entity.getPayload();
            if (payload != null && payload.has("taskId")) {
                taskId = payload.get("taskId").asInt();
            }
        }

        return new ApprovalDTO.ApprovalTaskRequestListItem(
                entity.getId(),
                entity.getRequestType(),
                entity.getDescription(),
                entity.getStatus(),
                entity.getRequesterUsername(),
                entity.getCreatedAt(),
                entity.getProcessedAt(),
                entity.getNotes(),
                taskId
        );
    }
}