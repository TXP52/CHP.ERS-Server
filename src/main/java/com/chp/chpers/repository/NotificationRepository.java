package com.chp.chpers.repository;

import com.chp.chpers.entity.NotificationEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface NotificationRepository extends JpaRepository<NotificationEntity, Integer>, JpaSpecificationExecutor<NotificationEntity> {

    @Query(value = """
        SELECT
            combined_results.notification_id,
            combined_results.status_id,
            combined_results.title,
            combined_results.content,
            combined_results.url,
            combined_results.navigation_payload,
            combined_results.created_at,
            combined_results.is_read
        FROM (
            -- Lấy thông báo riêng (TARGETED)
            (SELECT
                n.id AS notification_id,
                nus.id AS status_id,
                n.title,
                n.content,
                n.url,
                n.navigation_payload,
                n.created_at,
                nus.is_read
            FROM notifications n
            JOIN notification_user_status nus ON n.id = nus.notification_id
            WHERE nus.user_id = :userId AND n.is_deleted = false
            AND (:readStatus IS NULL OR nus.is_read = :readStatus)
        )
            UNION ALL
            -- Lấy thông báo chung (BROADCAST)
            (SELECT
                n.id AS notification_id,
                NULL AS status_id,
                n.title,
                n.content,
                n.url,
                n.navigation_payload,
                n.created_at,
                CASE WHEN urb.user_id IS NOT NULL THEN true ELSE false END AS is_read
            FROM notifications n
            LEFT JOIN user_read_broadcasts urb ON n.id = urb.notification_id AND urb.user_id = :userId
            WHERE n.notification_type = 'BROADCAST' AND n.is_deleted = false
            AND (:readStatus IS NULL OR (CASE WHEN urb.user_id IS NOT NULL THEN true ELSE false END) = :readStatus)
        )
        ) as combined_results
        ORDER BY combined_results.created_at DESC
        """,
            countQuery = """
        SELECT COUNT(*) FROM (
             (SELECT n.id FROM notifications n JOIN notification_user_status nus ON n.id = nus.notification_id
              WHERE nus.user_id = :userId AND n.is_deleted = false AND (:readStatus IS NULL OR nus.is_read = :readStatus))
            UNION ALL
             (SELECT n.id FROM notifications n LEFT JOIN user_read_broadcasts urb ON n.id = urb.notification_id AND urb.user_id = :userId
              WHERE n.notification_type = 'BROADCAST' AND n.is_deleted = false AND (:readStatus IS NULL OR (CASE WHEN urb.user_id IS NOT NULL THEN true ELSE false END) = :readStatus))
        ) as total
        """,
            nativeQuery = true)
    Page<Object[]> findCombinedNotificationsForUser(@Param("userId") Integer userId, @Param("readStatus") Boolean readStatus, Pageable pageable);

    @Query("SELECT COUNT(n) FROM NotificationEntity n WHERE n.notificationType = 'BROADCAST' AND n.isDeleted = false")
    long countTotalBroadcastNotifications();

    @Query("SELECT n.id FROM NotificationEntity n WHERE n.notificationType = 'BROADCAST' AND n.isDeleted = false")
    List<Integer> findAllBroadcastNotificationIds();
}