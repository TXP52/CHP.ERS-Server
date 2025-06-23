package com.chp.chpers.config.approval;

import com.chp.chpers.common.constant.ErrorEnum;
import com.chp.chpers.common.constant.OpEnum;
import com.chp.chpers.common.exception.ApprovalPendingException;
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
import org.springframework.stereotype.Component;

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
    private final PermissionRepository permissionRepo; // Thay thế ApplicationContext
    private final ObjectMapper objectMapper;

    @Around("@annotation(requiresApproval)")
    public Object handleApproval(ProceedingJoinPoint joinPoint, RequiresApproval requiresApproval) throws Throwable {
        if (ApprovalContext.isExecuting()) {
            return joinPoint.proceed();
        }

        Object[] args = joinPoint.getArgs();
        if (args.length == 0) {
            throw new IllegalStateException("Method with @RequiresApproval must have arguments.");
        }
        Object payloadDto = args[0];

        // ----- LOGIC MỚI ĐỂ TÌM NGƯỜI DUYỆT -----
        Set<RoleEntity> approverRoles = permissionRepo.findRolesByPermission(requiresApproval.resourceCode(), OpEnum.APPROVE);
        if (approverRoles.isEmpty()) {
            log.error("No approver role found for resource: {}", requiresApproval.resourceCode());
            // Ném lỗi rõ ràng để admin biết cần phải cấu hình
            throw new IllegalStateException("Chưa cấu hình vai trò có quyền phê duyệt cho resource: " + requiresApproval.resourceCode());
        }

        String description = resolveDescriptionTemplate(requiresApproval.descriptionTemplate(), payloadDto);

        ApprovalRequestEntity request = ApprovalRequestEntity.builder()
                .requestType(requiresApproval.resourceCode()) // Dùng resourceCode làm requestType
                .description(description)
                .status(0) // PENDING
                .payload(objectMapper.convertValue(payloadDto, JsonNode.class))
                .payloadClassName(payloadDto.getClass().getName())
                .requesterId(CommonUtils.getCurrentUserId())
                .requesterUsername(CommonUtils.getCurrentUserName())
                .assigneeRoles(approverRoles) // Gán danh sách vai trò có thể duyệt
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .history(objectMapper.createArrayNode())
                .build();

        approvalRepo.save(request);

        log.info("Approval request for resource '{}' created with ID {}. Assigned to roles: {}",
                request.getRequestType(), request.getId(), approverRoles.stream().map(RoleEntity::getName).toList());

        throw new ApprovalPendingException(request.getId());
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