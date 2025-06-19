package com.chp.chpers.entity;

import jakarta.persistence.*;
import lombok.*;

import java.io.Serializable;
import java.time.LocalDateTime;

@Entity
@Table(name = "user_read_broadcasts")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@IdClass(UserReadBroadcastEntity.UserReadBroadcastId.class) // Sử dụng IdClass cho khóa chính composite
public class UserReadBroadcastEntity {

    @Id
    @Column(name = "user_id")
    private Integer userId;

    @Id
    @Column(name = "notification_id")
    private Integer notificationId;

    @Column(name = "read_at", nullable = false)
    private LocalDateTime readAt;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class UserReadBroadcastId implements Serializable {
        private Integer userId;
        private Integer notificationId;
    }
}