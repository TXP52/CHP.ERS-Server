package com.chp.chpers.entity;

import com.chp.chpers.common.constant.CertificateTypeEnum; // Giả sử bạn muốn dùng Enum này ở đây
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.proxy.HibernateProxy; // Thêm import

import java.time.LocalDateTime; // Thêm import
import java.util.HashSet;
import java.util.Objects; // Thêm import
import java.util.Set;

@Entity
@Table(name = "certificate_templates", uniqueConstraints = {
        @UniqueConstraint(columnNames = "name", name = "uk_certificate_template_name")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CertificateTemplateEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(nullable = false, length = 255)
    private String name;

    @Column(length = 1000)
    private String description;

    @Column(length = 255)
    private String issuingOrganization;

    @Enumerated(EnumType.STRING)
    @Column(name = "default_certificate_type")
    private CertificateTypeEnum defaultCertificateType; // Loại mặc định khi tạo chứng chỉ từ template này

    @Column(name = "default_validity_months")
    private Integer defaultValidityMonths; // Thời hạn hiệu lực mặc định (số tháng), null nếu không xác định

    @OneToMany(mappedBy = "template", fetch = FetchType.LAZY) // Không cascade từ template xuống certificate của user
    private Set<CertificateEntity> userCertificates = new HashSet<>();

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
            name = "certificate_template_provides_skills",
            joinColumns = @JoinColumn(name = "certificate_template_id"),
            inverseJoinColumns = @JoinColumn(name = "skill_id")
    )
    private Set<SkillEntity> providedSkills = new HashSet<>();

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

    // Không cần history JSON cho template vì đây là dữ liệu danh mục,
    // việc thay đổi có thể log qua bảng log nghiệp vụ riêng nếu cần thiết.

    @Override
    public final boolean equals(Object o) {
        if (this == o) return true;
        if (o == null) return false;
        Class<?> oEffectiveClass = o instanceof HibernateProxy ? ((HibernateProxy) o).getHibernateLazyInitializer().getPersistentClass() : o.getClass();
        Class<?> thisEffectiveClass = this instanceof HibernateProxy ? ((HibernateProxy) this).getHibernateLazyInitializer().getPersistentClass() : this.getClass();
        if (thisEffectiveClass != oEffectiveClass) return false;
        CertificateTemplateEntity that = (CertificateTemplateEntity) o;
        return getId() != null && Objects.equals(getId(), that.getId());
    }

    @Override
    public final int hashCode() {
        return this instanceof HibernateProxy ? ((HibernateProxy) this).getHibernateLazyInitializer().getPersistentClass().hashCode() : getClass().hashCode();
    }
}