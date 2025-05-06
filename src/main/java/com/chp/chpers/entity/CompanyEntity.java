package com.chp.chpers.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "Company")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CompanyEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne
    @JoinColumn(name = "director_id")
    private UserEntity director;
    
    private String name;
    
    @Column(name = "tax_code")
    private String taxCode;
    
    private String address;
    private String phone;
    private String email;
    private String logo;
    
    @Column(name = "representative_name")
    private String representativeName;
    
    @Column(name = "established_date")
    private LocalDate establishedDate;
    
    private String industry;
    private String website;
    private LocalDateTime createdAt;
    private String createdBy;
    private LocalDateTime updatedAt;
    private String updatedBy;
    private Boolean isDeleted;
    
    @Version
    private Integer version;
    
    private String history;
    
    @OneToMany(mappedBy = "company")
    private Set<CompanyProjectEntity> companyProjects = new HashSet<>();
    
    @OneToMany(mappedBy = "company")
    private Set<EmployeeContractEntity> employeeContracts = new HashSet<>();
}