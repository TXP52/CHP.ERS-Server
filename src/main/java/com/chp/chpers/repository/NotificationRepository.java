package com.chp.chpers.repository;

import com.chp.chpers.entity.NotificationEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface NotificationRepository extends JpaRepository<NotificationEntity, Integer> {

    @Query(value = """
        SELECT * FROM (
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
            WHERE nus.user_id = :userId AND n.is_deleted = false)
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
            WHERE n.notification_type = 'BROADCAST' AND n.is_deleted = false)
        ) as combined_results
        ORDER BY created_at DESC -- Sắp xếp toàn bộ kết quả
        LIMIT :#{#pageable.pageSize} OFFSET :#{#pageable.offset} -- Áp dụng phân trang thủ công
        """,
            countQuery = """
        -- Câu query để đếm tổng số lượng bản ghi
        SELECT COUNT(*) FROM (
            (SELECT n.id FROM notifications n JOIN notification_user_status nus ON n.id = nus.notification_id WHERE nus.user_id = :userId AND n.is_deleted = false)
            UNION ALL
            (SELECT n.id FROM notifications n WHERE n.notification_type = 'BROADCAST' AND n.is_deleted = false)
        ) as total
        """,
            nativeQuery = true)
    Page<Object[]> findCombinedNotificationsForUser(@Param("userId") Integer userId, Pageable pageable);

    @Query("SELECT COUNT(n) FROM NotificationEntity n WHERE n.notificationType = 'BROADCAST' AND n.isDeleted = false")
    long countTotalBroadcastNotifications();
}