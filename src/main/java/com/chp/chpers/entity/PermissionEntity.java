package com.chp.chpers.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "permissions")
@Getter
@Setter
@NoArgsConstructor
public class PermissionEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(unique = true, nullable = false)
    private String name;

    private String description;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "parent_id")
    private PermissionEntity parentPermission;

    @OneToMany(mappedBy = "parentPermission", cascade = CascadeType.ALL)
    private Set<PermissionEntity> childPermissions = new HashSet<>();

    @ManyToMany(mappedBy = "permissions")
    private Set<RoleEntity> roles = new HashSet<>();

//    @ManyToMany(mappedBy = "permissions")
//    private Set<UserEntity> users = new HashSet<>();
}