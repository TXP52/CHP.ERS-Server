package com.chp.chpers.repository;

import com.chp.chpers.entity.NotificationUserStatusEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List; // Thêm import
import java.util.Optional;

public interface NotificationUserStatusRepository extends JpaRepository<NotificationUserStatusEntity, Long> {
    Optional<NotificationUserStatusEntity> findByUser_IdAndNotification_Id(Integer userId, Integer notificationId);

    @Modifying
    @Query("UPDATE NotificationUserStatusEntity nus SET nus.isRead = true, nus.readAt = CURRENT_TIMESTAMP WHERE nus.user.id = :userId AND nus.id = :notificationUserStatusId AND nus.isRead = false")
    int markAsRead(@Param("userId") Integer userId, @Param("notificationUserStatusId") Long notificationUserStatusId);

    long countByUser_IdAndIsReadFalse(Integer userId);

    /**
     * Đánh dấu đã đọc hàng loạt cho các thông báo TARGETED.
     * @param userId ID của người dùng để đảm bảo bảo mật.
     * @param ids Danh sách các ID của bản ghi NotificationUserStatusEntity cần cập nhật.
     */
    @Modifying
    @Query("UPDATE NotificationUserStatusEntity nus SET nus.isRead = true, nus.readAt = CURRENT_TIMESTAMP WHERE nus.user.id = :userId AND nus.id IN :ids AND nus.isRead = false")
    void markAsReadInBulk(@Param("userId") Integer userId, @Param("ids") List<Long> ids);

    /**
     * Tìm tất cả các bản ghi status của một user trong một danh sách ID cho trước.
     * Dùng để xác định các thông báo TARGETED.
     */
    List<NotificationUserStatusEntity> findByIdInAndUser_Id(List<Long> ids, Integer userId);

    @Modifying
    @Query("UPDATE NotificationUserStatusEntity nus SET nus.isRead = true, nus.readAt = CURRENT_TIMESTAMP WHERE nus.user.id = :userId AND nus.isRead = false")
    void markAllAsReadForUser(@Param("userId") Integer userId);

    List<NotificationUserStatusEntity> findAllByNotification_Id(Integer notificationId);

}