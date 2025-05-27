package com.chp.chpers.entity;

import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDateTime;

@Entity
@Data
@Table(name = "permission_audit_logs")
public class PermissionAuditLogEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String username;
    private String targetObject;
    private String permission;
    private boolean result;
    private String reason;
    private LocalDateTime timestamp;
}