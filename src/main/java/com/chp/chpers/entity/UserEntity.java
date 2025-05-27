package com.chp.chpers.entity;

import com.chp.chpers.common.constant.UserStatusEnum;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;

@Entity
@Table(name = "users")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserEntity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne
    @JoinColumn(name = "department_id")
    private DepartmentEntity department;

    private String email;

    private String username;

    @Column(name = "password", length = 1024)
    private String password;

    @Column(name = "old_password", length = 512)
    private String oldPassword;

    @Column(name = "google_id", length = 512)
    private String googleId;

    private UserStatusEnum status;

    @Column(name = "avatar_url", length = 512)
    private String avatarUrl;

    @Column(name = "refresh_token", columnDefinition = "TEXT")
    private String refreshToken;

    private LocalDateTime createdAt;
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

    @OneToMany(mappedBy = "user")
    private Set<EmployeeContractEntity> employeeContracts = new HashSet<>();

    @OneToMany(mappedBy = "user")
    private Set<UserCertificateEntity> certificates = new HashSet<>();

    @OneToOne(mappedBy = "user")
    private UserInfoEntity userInfo;

    // User ↔ Role (Many-to-Many)
    @ManyToMany
    @JoinTable(
            name = "UserRole",
            joinColumns = @JoinColumn(name = "user_id"),
            inverseJoinColumns = @JoinColumn(name = "role_id")
    )
    private Set<RoleEntity> roles = new HashSet<>();

    // Direct User ↔ Permission overrides
    @OneToMany(mappedBy = "user", cascade = CascadeType.ALL, orphanRemoval = true)
    private Set<UserPermissionEntity> userPermissions = new HashSet<>();

//    @OneToMany(mappedBy = "user")
//    private Set<UserSkillEntity> skills = new HashSet<>();
    @Transient
    public Set<PermissionEntity> getPermissions() {
        return this.userPermissions.stream()
                .map(UserPermissionEntity::getPermission)
                .collect(Collectors.toSet());
    }






}