package com.chp.chpers.service.impl;

import com.chp.chpers.entity.PermissionAuditLogEntity;
import com.chp.chpers.repository.PermissionAuditLogRepository;
import com.chp.chpers.service.AuditService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuditServiceImpl implements AuditService {

    private final PermissionAuditLogRepository permissionAuditLogRepository;

    // Các phương thức audit khác có thể đã tồn tại ở đây...

    /**
     * Ghi log kiểm tra quyền truy cập
     */
    public void logPermissionCheck(String username, Object targetObject,
                                   String permission, boolean result, String reason) {
        PermissionAuditLogEntity auditLog = new PermissionAuditLogEntity();
        auditLog.setUsername(username);
        auditLog.setTargetObject(targetObject != null ? targetObject.toString() : "null");
        auditLog.setPermission(permission);
        auditLog.setResult(result);
        auditLog.setReason(reason);
        auditLog.setTimestamp(LocalDateTime.now());

        permissionAuditLogRepository.save(auditLog);
    }
}