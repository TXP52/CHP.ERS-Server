package com.chp.chpers.entity;

import com.chp.chpers.common.constant.OpEnum;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.proxy.HibernateProxy;

import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

@Entity
@Table(
        name = "permissions",
        uniqueConstraints = {
                // Giữ khoá duy nhất cũ để code legacy vẫn lookup theo name
                @UniqueConstraint(name = "uk_permission_name", columnNames = { "name" }),
                // Khoá duy nhất mới: mỗi (resource, operation) chỉ xuất hiện 1 lần
                @UniqueConstraint(
                        name = "uk_permission_resource_operation",
                        columnNames = { "resource_id", "operation" }
                )
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PermissionEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    /** Chuỗi quyền legacy, tự sinh từ resource + operation - KHÔNG cập nhật tay */
    @Column(nullable = false, length = 100, updatable = false)
    private String name;               // Ví dụ "PROJECT:UPDATE"

    @Column(length = 255)
    private String description;

    /* ==== Mô hình mới (resource / operation) ==== */

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "resource_id")
    private ResourceEntity resource;   // Ví dụ "PROJECT"

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private OpEnum operation;          // READ | CREATE | UPDATE | DELETE | EXPORT | CUSTOM

    /* ==== Phân cấp permission (nếu dùng) ==== */

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "parent_id")
    private PermissionEntity parent;   // Quyền cha (có thể null)

    @OneToMany(mappedBy = "parent")
    private Set<PermissionEntity> children = new HashSet<>();

    /* ==== Quan hệ với Role & User ==== */

    @ManyToMany(mappedBy = "permissions")
    private Set<RoleEntity> roles = new HashSet<>();

    @OneToMany(mappedBy = "permission", cascade = CascadeType.ALL, orphanRemoval = true)
    private Set<UserPermissionEntity> userPermissions = new HashSet<>();

    /* ==== Tính lại trường name trước khi insert/update ==== */

    @PrePersist
    @PreUpdate
    private void computeName() {
        if (resource != null && operation != null) {
            this.name = resource.getCode() + ":" + operation.name();
        }
    }
    @Override
    public String toString() {
        return "PermissionEntity{" +
                "id=" + id +
                ", name='" + name + '\'' +
                ", description='" + description + '\'' +
                '}';
    }

    @Override
    public final boolean equals(Object o) {
        if (this == o) return true;
        if (o == null) return false;
        Class<?> oEffectiveClass = o instanceof HibernateProxy ? ((HibernateProxy) o).getHibernateLazyInitializer().getPersistentClass() : o.getClass();
        Class<?> thisEffectiveClass = this instanceof HibernateProxy ? ((HibernateProxy) this).getHibernateLazyInitializer().getPersistentClass() : this.getClass();
        if (thisEffectiveClass != oEffectiveClass) return false;
        PermissionEntity that = (PermissionEntity) o;
        return getId() != null && Objects.equals(getId(), that.getId());
    }

    @Override
    public final int hashCode() {
        return this instanceof HibernateProxy ? ((HibernateProxy) this).getHibernateLazyInitializer().getPersistentClass().hashCode() : getClass().hashCode();
    }
}
