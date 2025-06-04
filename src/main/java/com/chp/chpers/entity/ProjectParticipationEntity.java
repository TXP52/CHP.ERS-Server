package com.chp.chpers.entity;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "project_participations")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProjectParticipationEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private UserEntity user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "project_category_id", nullable = false)
    private ProjectCategoryEntity projectCategory;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "worked_for_company_category_id", nullable = true) // Liên kết tùy chọn
    private CompanyCategoryEntity workedForCompanyCategory;

    @Column(name = "project_name_snapshot", length = 255)
    private String projectNameSnapshot;

    @Column(name = "project_role", nullable = false, length = 255)
    private String projectRole;

    @Lob
    @Column(name = "responsibilities", columnDefinition = "TEXT")
    private String responsibilities;

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    @Column(name = "end_date") // Có thể null nếu dự án đang diễn ra
    private LocalDate endDate;

    @Column(name = "team_size")
    private Integer teamSize;

    @Lob
    @Column(name = "technologies_used", columnDefinition = "TEXT")
    private String technologiesUsed; // Có thể lưu dưới dạng JSON string hoặc text phân tách bằng dấu phẩy

    @Lob
    @Column(name = "achievements", columnDefinition = "TEXT")
    private String achievements;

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

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "history", columnDefinition = "jsonb")
    private JsonNode history;
}