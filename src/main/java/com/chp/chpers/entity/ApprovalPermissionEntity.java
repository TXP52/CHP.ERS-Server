package com.chp.chpers.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "ApprovalPermission")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ApprovalPermissionEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne
    @JoinColumn(name = "approval_rule_id")
    private ApprovalRuleEntity approvalRule;

    @ManyToOne
    @JoinColumn(name = "role_id")
    private RoleEntity role;

    private String description;
    private LocalDateTime createdAt;
    private String createdBy;
    private LocalDateTime updatedAt;
    private String updatedBy;
    private Boolean isDeleted;
}