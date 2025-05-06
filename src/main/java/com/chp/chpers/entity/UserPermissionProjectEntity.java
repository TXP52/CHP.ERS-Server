package com.chp.chpers.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "UserPermissionProject")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserPermissionProjectEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne
    @JoinColumn(name = "user_id")
    private UserEntity user;
    
    @ManyToOne
    @JoinColumn(name = "project_id")
    private ProjectEntity project;
    
    @Column(name = "is_owner")
    private Boolean isOwner;
    
    @Column(name = "is_editor")
    private Boolean isEditor;
    
    @Column(name = "is_client")
    private Boolean isClient;
    
    @Column(name = "is_collaborator")
    private Boolean isCollaborator;
    
    @Column(name = "is_advisor")
    private Boolean isAdvisor;
    
    private LocalDateTime createdAt;
    private String createdBy;
    private LocalDateTime updatedAt;
    private String updatedBy;
    private Boolean isDeleted;
}