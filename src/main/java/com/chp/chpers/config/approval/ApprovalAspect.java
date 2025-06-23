package com.chp.chpers.config.approval;

import com.chp.chpers.common.exception.ApprovalPendingException;
import com.chp.chpers.entity.ApprovalRequestEntity;
import com.chp.chpers.repository.ApprovalRequestRepository;
import com.chp.chpers.service.approval.ApprovalAssignment;
import com.chp.chpers.service.approval.ApproverResolver;
import com.chp.chpers.util.CommonUtils;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.context.ApplicationContext;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Aspect
@Component
@RequiredArgsConstructor
@Slf4j
public class ApprovalAspect {

    private final ApprovalRequestRepository approvalRepo;
    private final ObjectMapper objectMapper;
    private final ApplicationContext context;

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

        ApproverResolver resolver = context.getBean(requiresApproval.approverStrategy(), ApproverResolver.class);
        ApprovalAssignment assignment = resolver.resolve(payloadDto);
        String description = resolveDescriptionTemplate(requiresApproval.descriptionTemplate(), payloadDto);

        ApprovalRequestEntity request = ApprovalRequestEntity.builder()
                .requestType(requiresApproval.requestType())
                .description(description)
                .status(0) // PENDING
                .payload(objectMapper.convertValue(payloadDto, JsonNode.class))
                .payloadClassName(payloadDto.getClass().getName())
                .requesterId(CommonUtils.getCurrentUserId())
                .requesterUsername(CommonUtils.getCurrentUserName())
                .assigneeId(assignment.getUserId())
                .assigneeRoleId(assignment.getRoleId())
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .history(objectMapper.createArrayNode())
                .build();

        approvalRepo.save(request);

        log.info("Approval request of type '{}' created with ID {}. Assigned to userId: {}, roleId: {}",
                request.getRequestType(), request.getId(), request.getAssigneeId(), request.getAssigneeRoleId());

        // **ĐÂY LÀ THAY ĐỔI QUAN TRỌNG NHẤT**
        // Thay vì `return request.getId()`, chúng ta ném exception để ngắt luồng.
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
                return match.group(0);
            }
        });
    }
}
