// File: src/main/java/com/chp/chpers/entity/ApprovalRequestEntity.java
package com.chp.chpers.entity;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "approval_requests")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ApprovalRequestEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "request_type", nullable = false, length = 100)
    private String requestType;

    @Column(nullable = false, length = 255)
    private String description;

    @Column(nullable = false)
    private Integer status;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "payload", columnDefinition = "jsonb", nullable = false)
    private JsonNode payload;

    @Column(name = "payload_class_name", nullable = false)
    private String payloadClassName;

    // === THÊM TRƯỜNG MỚI ===
    @Column(name = "target_method_name", nullable = false)
    private String targetMethodName; // Tên phương thức cần gọi, ví dụ: "createCompany"

    // ... (các trường còn lại giữ nguyên)
    @Column(name = "requester_id", nullable = false)
    private Integer requesterId;

    @Column(name = "requester_username", nullable = false)
    private String requesterUsername;

    @Column(name = "assignee_id")
    private Integer assigneeId;

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
            name = "approval_request_assignee_roles",
            joinColumns = @JoinColumn(name = "approval_request_id"),
            inverseJoinColumns = @JoinColumn(name = "role_id")
    )
    private Set<RoleEntity> assigneeRoles = new HashSet<>();

    @Column(name = "processed_by_id")
    private Integer processedById;

    @Column(name = "processed_by_username")
    private String processedByUsername;

    @Column(columnDefinition = "TEXT")
    private String notes;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @Column(name = "processed_at")
    private LocalDateTime processedAt;

    @Version
    private Integer version;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "history", columnDefinition = "jsonb")
    private JsonNode history;
}