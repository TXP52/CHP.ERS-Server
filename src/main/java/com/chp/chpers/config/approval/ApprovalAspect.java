package com.chp.chpers.config.approval;

import com.chp.chpers.common.constant.ErrorEnum;
import com.chp.chpers.common.constant.OpEnum;
import com.chp.chpers.common.event.notification.ApprovalRequestCreatedEvent;
import com.chp.chpers.common.exception.APIException;
import com.chp.chpers.common.exception.ApprovalPendingException;
import com.chp.chpers.config.security.authz.PermissionChecker; // <<< THÊM IMPORT
import com.chp.chpers.entity.ApprovalRequestEntity;
import com.chp.chpers.entity.RoleEntity;
import com.chp.chpers.repository.ApprovalRequestRepository;
import com.chp.chpers.repository.PermissionRepository;
import com.chp.chpers.util.CommonUtils;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Aspect
@Component
@RequiredArgsConstructor
@Slf4j
public class ApprovalAspect {

    private final ApprovalRequestRepository approvalRepo;
    private final PermissionRepository permissionRepo;
    private final ObjectMapper objectMapper;
    private final ApplicationEventPublisher eventPublisher;
    private final PermissionChecker permChecker; // <<< THÊM DEPENDENCY

    @Around("@annotation(requiresApproval)")
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public Object handleApproval(ProceedingJoinPoint joinPoint, RequiresApproval requiresApproval) throws Throwable {
        if (ApprovalContext.isExecuting()) {
            return joinPoint.proceed();
        }

        try {
            // Kiểm tra xem người dùng hiện tại có quyền APPROVE cho resource này không.
            // Nếu có, permChecker.check sẽ trả về true và không ném exception.
            if (permChecker.check(requiresApproval.resourceCode(), OpEnum.APPROVE)) {
                log.info("Approval bypass: User has APPROVE permission for resource '{}'. Executing directly.", requiresApproval.resourceCode());
                return joinPoint.proceed();
            }
        } catch (APIException e) {
            // Nếu permChecker.check ném APIException (ACCESS_DENIED), điều đó có nghĩa là người dùng
            // KHÔNG có quyền APPROVE. Đây là trường hợp mong đợi cho người dùng thông thường.
            log.debug("User does not have bypass permission for resource '{}'. Proceeding to create approval request.", requiresApproval.resourceCode());
        }


        // Lấy payload từ tham số đầu tiên của phương thức
        Object[] args = joinPoint.getArgs();
        if (args.length == 0) {
            throw new IllegalStateException("Method with @RequiresApproval must have arguments.");
        }
        Object payloadDto = args[0];

        // Tìm các vai trò có quyền phê duyệt cho resource này
        Set<RoleEntity> approverRoles = permissionRepo.findRolesByPermission(requiresApproval.resourceCode(), OpEnum.APPROVE);
        if (approverRoles.isEmpty()) {
            throw new APIException(ErrorEnum.INTERNAL_SERVER_ERROR, "Không có vai trò nào có quyền duyệt yêu cầu này. Vui lòng kiểm tra cấu hình quyền.");
        }

        String description = resolveDescriptionTemplate(requiresApproval.descriptionTemplate(), payloadDto);

        // Tạo yêu cầu phê duyệt
        ApprovalRequestEntity request = ApprovalRequestEntity.builder()
                .requestType(requiresApproval.resourceCode())
                .description(description)
                .status(0) // PENDING
                .payload(objectMapper.convertValue(payloadDto, JsonNode.class))
                .payloadClassName(payloadDto.getClass().getName())
                .targetMethodName(requiresApproval.targetMethodName())
                .requesterId(CommonUtils.getCurrentUserId())
                .requesterUsername(CommonUtils.getCurrentUserName())
                .assigneeRoles(approverRoles)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .history(objectMapper.createArrayNode())
                .build();

        ApprovalRequestEntity savedRequest = approvalRepo.save(request);

        // Phát sự kiện để gửi thông báo
        eventPublisher.publishEvent(new ApprovalRequestCreatedEvent(this, savedRequest.getId()));
        log.info("Published ApprovalRequestCreatedEvent for request ID: {}", savedRequest.getId());

        log.info("Approval request for resource '{}' created with ID {}. Assigned to roles: {}",
                savedRequest.getRequestType(), savedRequest.getId(), approverRoles.stream().map(RoleEntity::getName).toList());

        // Ném exception để dừng luồng thực thi gốc và thông báo cho client
        throw new ApprovalPendingException(savedRequest.getId());
    }

    private String resolveDescriptionTemplate(String template, Object dto) {
        Pattern pattern = Pattern.compile("\\{\\{(\\w+)\\}\\}");
        Matcher matcher = pattern.matcher(template);
        return matcher.replaceAll(match -> {
            try {
                JsonNode node = objectMapper.convertValue(dto, JsonNode.class);
                String fieldName = match.group(1);
                return node.has(fieldName) ? node.get(fieldName).asText() : match.group(0);
            } catch (Exception e) {
                log.warn("Could not resolve placeholder in approval description: {}", match.group(0), e);
                return match.group(0);
            }
        });
    }
}