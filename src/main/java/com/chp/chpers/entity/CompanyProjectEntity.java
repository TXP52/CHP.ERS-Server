package com.chp.chpers.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "CompanyProject")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CompanyProjectEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;
    
    @ManyToOne
    @MapsId("companyId")
    @JoinColumn(name = "company_id")
    private CompanyEntity company;
    
    @ManyToOne
    @MapsId("projectId")
    @JoinColumn(name = "project_id")
    private ProjectEntity project;

    @Column(name = "role_in_project")
    private Byte roleInProject;
    
    private String description;
    private LocalDateTime createdAt;
    private String createdBy;
    private LocalDateTime updatedAt;
    private String updatedBy;
    private Boolean isDeleted;
    
    @Version
    private Integer version;
    
    private String history;


}

