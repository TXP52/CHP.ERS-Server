package com.chp.chpers.entity;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;

@Entity
@Table(name = "notification_templates")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class NotificationTemplateEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "event_type", nullable = false, unique = true, length = 100)
    private String eventType;

    @Column(nullable = false, length = 50)
    private String channel; // "IN_APP", "EMAIL", etc.

    @Column(name = "title_template", nullable = false)
    private String titleTemplate;

    @Column(name = "content_template", columnDefinition = "TEXT")
    private String contentTemplate;

    @Column(name = "recipient_type", nullable = false, length = 50)
    private String recipientType;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "recipient_criteria", columnDefinition = "jsonb")
    private JsonNode recipientCriteria;

    @Column(name = "is_active", nullable = false)
    private Boolean isActive = true;

    // Audit fields
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
}