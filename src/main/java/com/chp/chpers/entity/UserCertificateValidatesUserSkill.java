package com.chp.chpers.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.proxy.HibernateProxy; // Thêm import

import java.time.LocalDateTime;
import java.util.Objects; // Thêm import

@Entity
@Table(name = "user_certificate_validates_user_skill",
        uniqueConstraints = {
                @UniqueConstraint(columnNames = {"user_certificate_id", "user_skill_id"}, name = "uk_user_cert_validates_skill")
        })
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserCertificateValidatesUserSkill {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_certificate_id", nullable = false)
    private CertificateEntity userCertificate;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_skill_id", nullable = false)
    private UserSkillEntity userSkill;

    @Column(length = 500)
    private String validationDescription;

    // Audit fields
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "created_by", length = 100, updatable = false)
    private String createdBy;

    // Không cần updatedAt, updatedBy cho bảng liên kết này nếu nó chỉ được tạo và xóa.
    // Nếu cho phép sửa description thì mới cần.

    @Override
    public final boolean equals(Object o) {
        if (this == o) return true;
        if (o == null) return false;
        Class<?> oEffectiveClass = o instanceof HibernateProxy ? ((HibernateProxy) o).getHibernateLazyInitializer().getPersistentClass() : o.getClass();
        Class<?> thisEffectiveClass = this instanceof HibernateProxy ? ((HibernateProxy) this).getHibernateLazyInitializer().getPersistentClass() : this.getClass();
        if (thisEffectiveClass != oEffectiveClass) return false;
        UserCertificateValidatesUserSkill that = (UserCertificateValidatesUserSkill) o;
        return getId() != null && Objects.equals(getId(), that.getId());
    }

    @Override
    public final int hashCode() {
        return this instanceof HibernateProxy ? ((HibernateProxy) this).getHibernateLazyInitializer().getPersistentClass().hashCode() : getClass().hashCode();
    }
}