package com.chp.chpers.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "ApprovalRule")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ApprovalRuleEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "entity_type")
    private String entityType;
    
    private String operation;
    private String description;
    private LocalDateTime createdAt;
    private String createdBy;
    private LocalDateTime updatedAt;
    private String updatedBy;
    private Boolean isDeleted;
    
    @Version
    private Integer version;
    
    private String history;
    
    @OneToMany(mappedBy = "approvalRule")
    private Set<ApprovalPermissionEntity> approvalPermissions = new HashSet<>();
    
    @OneToMany(mappedBy = "approvalRule")
    private Set<ApprovalRequestEntity> approvalRequests = new HashSet<>();
    
    @OneToMany(mappedBy = "approvalRule")
    private Set<DelegationEntity> delegations = new HashSet<>();
}