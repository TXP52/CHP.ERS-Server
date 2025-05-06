package com.chp.chpers.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "Client")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ClientEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    private String name;
    private String address;
    private String phone;
    private String email;
    
    @Column(name = "representative_name")
    private String representativeName;
    
    private String note;
    
    @Column(name = "tax_code")
    private String taxCode;
    
    private String industry;
    private String url;
    private Byte type;
    private LocalDateTime createdAt;
    private String createdBy;
    private LocalDateTime updatedAt;
    private String updatedBy;
    private Boolean isDeleted;
    
    @OneToMany(mappedBy = "client")
    private Set<ClientProjectEntity> clientProjects = new HashSet<>();
}