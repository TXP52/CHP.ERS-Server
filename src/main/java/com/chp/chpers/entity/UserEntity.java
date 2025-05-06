package com.chp.chpers.entity;

import io.netty.handler.codec.socks.SocksAuthRequest;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "User")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne
    @JoinColumn(name = "department_id")
    private DepartmentEntity department;
    
    private String email;
    private String username;
    private String password;
    
    @Column(name = "last_password")
    private String lastPassword;
    
    @Column(name = "last_changed_password")
    private LocalDateTime lastChangedPassword;
    
    private String googleId;
    private Integer status;
    
    @Column(name = "avatar_url")
    private String avatarUrl;
    
    private String code;
    
    @Column(name = "refresh_token")
    private String refreshToken;
    
    @Column(name = "verify_token")
    private String verifyToken;
    
    @Column(name = "reset_token")
    private String resetToken;
    
    private LocalDateTime createdAt;
    private String createdBy;
    private LocalDateTime updatedAt;
    private String updatedBy;
    private Boolean isDeleted;
    
    @Version
    private Integer version;
    
    private String history;
    
    @OneToMany(mappedBy = "director")
    private Set<CompanyEntity> directedCompanies = new HashSet<>();
    
    @OneToMany(mappedBy = "departmentHead") 
    private Set<DepartmentEntity> headedDepartments = new HashSet<>();
    
    @OneToMany(mappedBy = "delegateToUser")
    private Set<DelegationEntity> delegations = new HashSet<>();
    
    @OneToMany(mappedBy = "user")
    private Set<EmployeeContractEntity> employeeContracts = new HashSet<>();
    
    @OneToMany(mappedBy = "user")
    private Set<NotificationUserEntity> notifications = new HashSet<>();
    
    @OneToMany(mappedBy = "user")
    private Set<UserCertificateEntity> certificates = new HashSet<>();
    
    @OneToOne(mappedBy = "user")
    private UserInfoEntity userInfo;
    
    @OneToMany(mappedBy = "user")
    private Set<UserPermissionProjectEntity> projectPermissions = new HashSet<>();
    
    @ManyToMany
    @JoinTable(
        name = "UserRole",
        joinColumns = @JoinColumn(name = "user_id"),
        inverseJoinColumns = @JoinColumn(name = "role_id")
    )
    private Set<RoleEntity> roles = new HashSet<>();
    
    @OneToMany(mappedBy = "user")
    private Set<UserSkillEntity> skills = new HashSet<>();
    
    @OneToMany(mappedBy = "user")
    private Set<UserTaskEntity> tasks = new HashSet<>();


}