package com.chp.chpers.entity;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "companies")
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
    @Column(name = "version", nullable = false)
    private Integer version = 0;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "history", columnDefinition = "jsonb")
    private JsonNode history;
    
    @OneToMany(mappedBy = "company")
    private Set<EmployeeContractEntity> employeeContracts = new HashSet<>();
}