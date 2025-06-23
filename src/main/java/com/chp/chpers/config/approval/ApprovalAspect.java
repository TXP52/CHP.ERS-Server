package com.chp.chpers.config.approval;

// ... imports ...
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
    private final ApplicationContext context; // Để lấy bean resolver theo tên

    @Around("@annotation(requiresApproval)")
    public Object handleApproval(ProceedingJoinPoint joinPoint, RequiresApproval requiresApproval) throws Throwable {
        if (ApprovalContext.isExecuting()) {
            return joinPoint.proceed(); // Bỏ qua nếu là lời gọi từ ApprovalService
        }

        Object[] args = joinPoint.getArgs();
        if (args.length == 0) {
            throw new IllegalStateException("Method with @RequiresApproval must have arguments.");
        }
        Object payloadDto = args[0];

        // 1. Tìm người duyệt bằng Strategy Pattern
        ApproverResolver resolver = context.getBean(requiresApproval.approverStrategy(), ApproverResolver.class);
        ApprovalAssignment assignment = resolver.resolve(payloadDto);

        // 2. Tạo mô tả động từ template
        String description = resolveDescriptionTemplate(requiresApproval.descriptionTemplate(), payloadDto);

        // 3. Tạo và lưu yêu cầu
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

        // 4. Trả về ID của yêu cầu đã tạo
        return request.getId();
    }

    // Helper để thay thế placeholder trong template
    private String resolveDescriptionTemplate(String template, Object dto) {
        Pattern pattern = Pattern.compile("\\{\\{(\\w+)\\}\\}");
        Matcher matcher = pattern.matcher(template);
        return matcher.replaceAll(match -> {
            try {
                // Dùng reflection hoặc ObjectMapper để lấy giá trị field từ DTO
                JsonNode node = objectMapper.convertValue(dto, JsonNode.class);
                String fieldName = match.group(1);
                return node.has(fieldName) ? node.get(fieldName).asText() : match.group(0);
            } catch (Exception e) {
                return match.group(0); // Giữ nguyên nếu có lỗi
            }
        });
    }
}