package com.chp.chpers.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "user_info")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserInfoEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @OneToOne
    @JoinColumn(name = "user_id")
    private UserEntity user;

    @Column(name = "first_name")
    private String firstName;
    
    @Column(name = "last_name")
    private String lastName;
    
    private String address;
    private String phone;
    
    @Column(name = "date_of_birth")
    private LocalDate dateOfBirth;
    
    private String identification;
    
    @Column(name = "identification_issue_date")
    private LocalDate identificationIssueDate;
    
    @Column(name = "identification_issue_place")
    private String identificationIssuePlace;
    
    @Column(name = "identification_expiry_date")
    private LocalDate identificationExpiryDate;
    
    @Column(name = "insurance_id")
    private String insuranceId;
    
    @Column(name = "tax_id")
    private String taxId;
    
    @Column(name = "contact_name")
    private String contactName;
    
    @Column(name = "contact_phone")
    private String contactPhone;
    
    @Column(name = "contact_rel")
    private String contactRel;
    
    private String gender;
    private LocalDateTime createdAt;
    private String createdBy;
    private LocalDateTime updatedAt;
    private String updatedBy;
    private Boolean isDeleted;
    
    @Version
    private Integer version;
    
    private String history;
}