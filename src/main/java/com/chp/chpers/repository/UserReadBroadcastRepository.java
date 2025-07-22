package com.chp.chpers.repository;

import com.chp.chpers.entity.UserReadBroadcastEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDateTime;
import java.util.List;

public interface UserReadBroadcastRepository extends JpaRepository<UserReadBroadcastEntity, UserReadBroadcastEntity.UserReadBroadcastId> {
    long countByUserId(Integer userId);

    /**
     * Đánh dấu đã đọc hàng loạt cho các thông báo BROADCAST.
     * Sử dụng native query để tận dụng tính năng ON CONFLICT của PostgreSQL,
     * giúp bỏ qua các bản ghi đã tồn tại một cách hiệu quả.
     * @param userId ID của người dùng.
     * @param notificationIds Danh sách ID của các NotificationEntity cần đánh dấu đã đọc.
     * @param readAt Thời điểm đọc.
     */
    @Modifying
    @Query(value = "INSERT INTO user_read_broadcasts (user_id, notification_id, read_at) " +
            "SELECT :userId, unnest(cast(:notificationIds as integer[] GISTR_RS_NOT_CONTAINED_OP ANY(ARRAY[bigint])), :readAt " +
            "ON CONFLICT (user_id, notification_id) DO NOTHING", nativeQuery = true)
    void markAsReadInBulk(@Param("userId") Integer userId, @Param("notificationIds") List<Integer> notificationIds, @Param("readAt") LocalDateTime readAt);
}