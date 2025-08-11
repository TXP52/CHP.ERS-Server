package com.chp.chpers.config.approval;

import com.chp.chpers.common.constant.ErrorEnum;
import com.chp.chpers.common.constant.OpEnum;
import com.chp.chpers.common.event.notification.ApprovalRequestCreatedEvent;
import com.chp.chpers.common.exception.APIException;
import com.chp.chpers.common.exception.ApprovalPendingException;
import com.chp.chpers.config.security.authz.PermissionChecker;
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
    private final PermissionChecker permChecker;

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

        Set<RoleEntity> approverRoles = permissionRepo.findRolesByPermission(requiresApproval.resourceCode(), OpEnum.APPROVE);
        if (approverRoles.isEmpty()) {
            throw new APIException(ErrorEnum.INTERNAL_SERVER_ERROR, "Không có vai trò nào có quyền duyệt yêu cầu này. Vui lòng kiểm tra cấu hình quyền.");
        }

        String description = resolveDescriptionTemplate(requiresApproval.descriptionTemplate(), payloadDto);

        ApprovalRequestEntity request = ApprovalRequestEntity.builder()
                .requestType(requiresApproval.resourceCode())
                .description(description)
                .status(0)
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

        eventPublisher.publishEvent(new ApprovalRequestCreatedEvent(this, savedRequest.getId()));
        log.info("Published ApprovalRequestCreatedEvent for request ID: {}", savedRequest.getId());

        log.info("Approval request for resource '{}' created with ID {}. Assigned to roles: {}",
                savedRequest.getRequestType(), savedRequest.getId(), approverRoles.stream().map(RoleEntity::getName).toList());

        throw new ApprovalPendingException(savedRequest.getId());
    }

    private String resolveDescriptionTemplate(String template, Object dto) {
        Pattern pattern = Pattern.compile("\\{\\{([\\w.]+)\\}\\}");
        Matcher matcher = pattern.matcher(template);

        JsonNode rootNode = objectMapper.convertValue(dto, JsonNode.class);

        return matcher.replaceAll(match -> {
            String fullPath = match.group(1);
            try {
                String[] fields = fullPath.split("\\.");
                JsonNode currentNode = rootNode;
                for (String field : fields) {
                    if (currentNode == null || !currentNode.has(field)) {
                        return match.group(0);
                    }
                    currentNode = currentNode.get(field);
                }
                return currentNode.asText();
            } catch (Exception e) {
                log.warn("Could not resolve placeholder '{}' in approval description.", fullPath, e);
                return match.group(0);
            }
        });
    }
}