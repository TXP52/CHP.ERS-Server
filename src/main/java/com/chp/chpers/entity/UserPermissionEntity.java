package com.chp.chpers.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "user_permissions",
        uniqueConstraints = @UniqueConstraint(columnNames = {"user_id", "permission_id"}))
@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserPermissionEntity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne @JoinColumn(name = "user_id", nullable = false)
    private UserEntity user;

    @ManyToOne @JoinColumn(name = "permission_id", nullable = false)
    private PermissionEntity permission;

    // Expiration for this specific user-permission
    @Column(name = "expires_at")
    private LocalDateTime expiresAt;
}