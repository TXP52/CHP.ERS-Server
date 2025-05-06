package com.chp.chpers.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "Project")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ProjectEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne
    @JoinColumn(name = "parent_id")
    private ProjectEntity parent;
    
    @Column(name = "project_code")
    private String projectCode;
    
    private String title;
    private String content;
    private String description;
    private LocalDateTime createdAt;
    private String createdBy;
    private LocalDateTime updatedAt;
    private String updatedBy;
    private Boolean isDeleted;
    
    @Version
    private Integer version;
    
    private String history;
    
    @OneToMany(mappedBy = "parent")
    private Set<ProjectEntity> childProjects = new HashSet<>();
    
    @OneToMany(mappedBy = "project")
    private Set<ClientProjectEntity> clientProjects = new HashSet<>();
    
    @OneToMany(mappedBy = "project")
    private Set<CompanyProjectEntity> companyProjects = new HashSet<>();
    
    @OneToMany(mappedBy = "project")
    private Set<DocumentEntity> documents = new HashSet<>();
    
    @OneToMany(mappedBy = "project")
    private Set<TaskEntity> tasks = new HashSet<>();
    
    @OneToMany(mappedBy = "project")
    private Set<UserPermissionProjectEntity> userPermissions = new HashSet<>();
}