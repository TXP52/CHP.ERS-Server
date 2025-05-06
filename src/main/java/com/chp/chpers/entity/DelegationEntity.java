package com.chp.chpers.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "Delegation")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class DelegationEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne
    @JoinColumn(name = "approval_rule_id")
    private ApprovalRuleEntity approvalRule;
    
    @ManyToOne
    @JoinColumn(name = "delegate_to_user_id")
    private UserEntity delegateToUser;
    
    private String description;
    
    @Column(name = "valid_from")
    private LocalDateTime validFrom;
    
    @Column(name = "valid_to")
    private LocalDateTime validTo;
    
    private LocalDateTime createdAt;
    private String createdBy;
    private LocalDateTime updatedAt;
    private String updatedBy;
    
    @Column(name = "is_active")
    private Boolean isActive;
    
    @Version
    private Integer version;
    
    private String history;
}