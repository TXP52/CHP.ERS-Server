package com.chp.chpers.common.listener;

import com.chp.chpers.common.event.approval.ApprovalExecutedEvent;
import com.chp.chpers.config.approval.ApprovalContext;
import com.chp.chpers.entity.ApprovalRequestEntity;
import com.chp.chpers.entity.FailedApprovalEventEntity;
import com.chp.chpers.repository.FailedApprovalEventRepository;
import com.chp.chpers.service.CompanyService;
import com.chp.chpers.service.DepartmentService;
import com.chp.chpers.service.ProjectService;
import com.chp.chpers.service.UserService;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.exception.ExceptionUtils;
import org.springframework.context.ApplicationContext;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.lang.reflect.Method;
import java.time.LocalDateTime;
import java.util.Map;

@Component
@RequiredArgsConstructor
@Slf4j
public class GenericApprovalListener {

    private final ApplicationContext applicationContext;
    private final ObjectMapper objectMapper;
    private final FailedApprovalEventRepository failedEventRepo;

    // Ánh xạ từ `requestType` (resource code) sang class Service tương ứng
    private static final Map<String, Class<?>> SERVICE_MAP = Map.of(
            "COMPANY", CompanyService.class,
            "DEPARTMENT", DepartmentService.class,
            "PROJECT", ProjectService.class,
            "USER", UserService.class
            // Thêm các cặp key-value khác ở đây khi có thêm luồng phê duyệt mới
    );

    @Async
    @EventListener(ApprovalExecutedEvent.class)
    @Transactional
    public void handleApprovalExecution(ApprovalExecutedEvent event) {
        ApprovalRequestEntity request = event.getRequest();
        String requestType = request.getRequestType();

        Class<?> serviceClass = SERVICE_MAP.get(requestType);
        if (serviceClass == null) {
            log.error("No service class mapped for request type: '{}'. Cannot execute approval for request ID: {}", requestType, request.getId());
            return;
        }

        try {
            ApprovalContext.start();
            log.info("Executing approved action for request ID: {}, Type: {}", request.getId(), requestType);

            // 1. Lấy bean của service từ ApplicationContext
            Object serviceBean = applicationContext.getBean(serviceClass);

            // 2. Deserialize payload về đúng class DTO
            Class<?> payloadClass = Class.forName(request.getPayloadClassName());
            Object payloadDto = objectMapper.treeToValue(request.getPayload(), payloadClass);

            // 3. Tìm và gọi phương thức đích bằng Reflection
            String methodName = request.getTargetMethodName();
            Method targetMethod = serviceBean.getClass().getMethod(methodName, payloadClass);
            targetMethod.invoke(serviceBean, payloadDto);

            log.info("Successfully executed action '{}' for request ID: {}", methodName, request.getId());

        } catch (Exception e) {
            // Xử lý lỗi và đưa vào Dead Letter Queue
            log.error("Failed to execute approved action for request ID: {}. Error: {}", request.getId(), e.getMessage(), e);
            FailedApprovalEventEntity failedEvent = FailedApprovalEventEntity.builder()
                    .approvalRequestId(request.getId())
                    .eventType(event.getClass().getSimpleName())
                    .originalPayload(request.getPayload().deepCopy())
                    .errorMessage(e.getMessage())
                    .stackTrace(ExceptionUtils.getStackTrace(e))
                    .status("NEW")
                    .retryCount(0)
                    .createdAt(LocalDateTime.now())
                    .updatedAt(LocalDateTime.now())
                    .build();
            failedEventRepo.save(failedEvent);
        } finally {
            ApprovalContext.end();
        }
    }
}