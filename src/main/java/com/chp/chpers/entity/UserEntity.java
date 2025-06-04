package com.chp.chpers.entity;

import com.chp.chpers.common.constant.UserStatusEnum;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.proxy.HibernateProxy;
import org.hibernate.type.SqlTypes;
import com.fasterxml.jackson.databind.JsonNode;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Entity
@Table(name = "users")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
// Chỉ dùng id để equals/hashCode
public class UserEntity {
    
    @Id 
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @EqualsAndHashCode.Include // Chỉ dùng id để equals/hashCode
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY)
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
    @Column(name = "version", nullable = false)
    private Integer version = 1;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "history", columnDefinition = "jsonb")
    private JsonNode history;

    @OneToMany(mappedBy = "director", fetch = FetchType.LAZY)
    private Set<CompanyEntity> directedCompanies = new HashSet<>();

    @OneToMany(mappedBy = "departmentHead", fetch = FetchType.LAZY)
    private Set<DepartmentEntity> headedDepartments = new HashSet<>();

    @OneToMany(mappedBy = "user", fetch = FetchType.LAZY)
    private Set<EmployeeContractEntity> employeeContracts = new HashSet<>();

    @OneToMany(mappedBy = "user", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private Set<CertificateEntity> certificates = new HashSet<>();

    @OneToOne(mappedBy = "user", fetch = FetchType.LAZY)
    private UserInfoEntity userInfo;

    // Trong UserEntity.java
    @OneToMany(mappedBy = "user", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private Set<WorkExperienceEntity> workExperiences = new HashSet<>();

    @OneToMany(mappedBy = "user", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private Set<ProjectParticipationEntity> projectParticipations = new HashSet<>();

    // User ↔ Role (Many-to-Many) - SỬA TÊN BẢNG
    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
            name = "user_role", // Đổi từ UserRole thành user_role
            joinColumns = @JoinColumn(name = "user_id"),
            inverseJoinColumns = @JoinColumn(name = "role_id")
    )
    private Set<RoleEntity> roles = new HashSet<>();

    // Direct User ↔ Permission overrides
    @OneToMany(mappedBy = "user", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private Set<UserPermissionEntity> userPermissions = new HashSet<>();

    @Transient
    public Set<PermissionEntity> getPermissions() {
        if (this.userPermissions == null) {
            return new HashSet<>();
        }
        return this.userPermissions.stream()
                .filter(up -> up != null && up.getPermission() != null)
                .map(UserPermissionEntity::getPermission)
                .collect(Collectors.toSet());
    }

    // Helper methods to avoid null collections
    public Set<RoleEntity> getRoles() {
        if (roles == null) {
            roles = new HashSet<>();
        }
        return roles;
    }

    public Set<UserPermissionEntity> getUserPermissions() {
        if (userPermissions == null) {
            userPermissions = new HashSet<>();
        }
        return userPermissions;
    }

    // Custom toString để tránh lazy loading
    @Override
    public String toString() {
        return "UserEntity{" +
                "id=" + id +
                ", email='" + email + '\'' +
                ", username='" + username + '\'' +
                ", status=" + status +
                '}';
    }

    @Override
    public final boolean equals(Object o) {
        if (this == o) return true;
        if (o == null) return false;
        Class<?> oEffectiveClass = o instanceof HibernateProxy ? ((HibernateProxy) o).getHibernateLazyInitializer().getPersistentClass() : o.getClass();
        Class<?> thisEffectiveClass = this instanceof HibernateProxy ? ((HibernateProxy) this).getHibernateLazyInitializer().getPersistentClass() : this.getClass();
        if (thisEffectiveClass != oEffectiveClass) return false;
        UserEntity that = (UserEntity) o;
        return getId() != null && Objects.equals(getId(), that.getId());
    }

    @Override
    public final int hashCode() {
        return this instanceof HibernateProxy ? ((HibernateProxy) this).getHibernateLazyInitializer().getPersistentClass().hashCode() : getClass().hashCode();
    }
}