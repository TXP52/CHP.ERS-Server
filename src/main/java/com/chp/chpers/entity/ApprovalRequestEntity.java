package com.chp.chpers.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "ApprovalRequest")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ApprovalRequestEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne
    @JoinColumn(name = "approval_rule_id")
    private ApprovalRuleEntity approvalRule;

    @Column(name = "entity_type")
    private String entityType;
    
    @Column(name = "entity_id")
    private Integer entityId;
    
    private String operation;
    private String payload;
    
    @Column(name = "requested_by")
    private String requestedBy;
    
    private Integer status;
    
    @Column(name = "approved_by")
    private String approvedBy;
    
    @Column(name = "approved_at")
    private LocalDateTime approvedAt;
    
    private String comment;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private String updatedBy;
    private Boolean isDeleted;
    
    @Version
    private Integer version;
    
    private String history;
}