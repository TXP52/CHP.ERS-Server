package com.chp.chpers.entity;

import com.chp.chpers.common.constant.CertificateTypeEnum;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.proxy.HibernateProxy;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

// <<< THAY ĐỔI: Đổi tên class từ CertificateTemplateEntity -> CertificateStandardEntity
@Entity
// <<< THAY ĐỔI: Đổi tên bảng từ certificate_templates -> certificate_standards
@Table(name = "certificate_standards", uniqueConstraints = {
        @UniqueConstraint(columnNames = "name", name = "uk_certificate_standard_name")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CertificateStandardEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(nullable = false, length = 255)
    private String name; // Tên chuẩn hóa, ví dụ: "PMP", "Bằng Đại học Kỹ sư"

    @Column(length = 1000)
    private String description;

    @Column(length = 255, nullable = true) // <<< THAY ĐỔI: Cho phép null vì không phải lúc nào cũng có tổ chức cấp chuẩn
    private String issuingOrganization; // Tổ chức cấp chuẩn (nếu có), ví dụ: "PMI"

    @Enumerated(EnumType.STRING)
    @Column(name = "type") // <<< THAY ĐỔI: Tên trường cho gọn
    private CertificateTypeEnum type;

    // <<< THAY ĐỔI: Bỏ trường defaultValidityMonths, vì đó là thông tin chi tiết

    // <<< THAY ĐỔI: Sửa mappedBy và tên biến để rõ nghĩa hơn
    @OneToMany(mappedBy = "standard", fetch = FetchType.LAZY)
    private Set<CertificateEntity> certificateInstances = new HashSet<>();

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
            // <<< THAY ĐỔI: Đổi tên bảng join
            name = "certificate_standard_validates_skills",
            joinColumns = @JoinColumn(name = "certificate_standard_id"),
            inverseJoinColumns = @JoinColumn(name = "skill_id")
    )
    private Set<SkillEntity> validatedSkills = new HashSet<>();

    // Audit fields
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "created_by", length = 100, updatable = false)
    private String createdBy;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @Column(name = "updated_by", length = 100)
    private String updatedBy;

    @Column(name = "is_deleted", nullable = false)
    private Boolean isDeleted = false;

    @Version
    @Column(name = "version", nullable = false)
    private Integer version = 1;

    // Các phương thức equals và hashCode giữ nguyên
    @Override
    public final boolean equals(Object o) {
        if (this == o) return true;
        if (o == null) return false;
        Class<?> oEffectiveClass = o instanceof HibernateProxy ? ((HibernateProxy) o).getHibernateLazyInitializer().getPersistentClass() : o.getClass();
        Class<?> thisEffectiveClass = this instanceof HibernateProxy ? ((HibernateProxy) this).getHibernateLazyInitializer().getPersistentClass() : this.getClass();
        if (thisEffectiveClass != oEffectiveClass) return false;
        CertificateStandardEntity that = (CertificateStandardEntity) o;
        return getId() != null && Objects.equals(getId(), that.getId());
    }

    @Override
    public final int hashCode() {
        return this instanceof HibernateProxy ? ((HibernateProxy) this).getHibernateLazyInitializer().getPersistentClass().hashCode() : getClass().hashCode();
    }
}