package com.chp.chpers.repository;

import com.chp.chpers.entity.NotificationRecipientEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface NotificationRecipientRepository extends JpaRepository<NotificationRecipientEntity, Long> {

    @Modifying
    @Query("UPDATE NotificationRecipientEntity nr SET nr.status = true, nr.updatedAt = :updatedAt " +
            "WHERE nr.userId = :userId AND nr.notificationId IN :notificationIds AND nr.status = false")
    int markNotificationsAsReadByIds(@Param("userId") Long userId,
                                     @Param("notificationIds") List<Long> notificationIds,
                                     @Param("updatedAt") LocalDateTime updatedAt);

    @Query("SELECT COUNT(nr) FROM NotificationRecipientEntity nr " +
            "WHERE nr.userId = :id AND nr.status = false " +
            "AND EXISTS (SELECT n FROM NotificationEntity n WHERE n.id = nr.notificationId AND n.is_deleted = false)")
    Long countUnreadNotifications(@Param("id") Long id);

    @Modifying
    @Query("UPDATE NotificationRecipientEntity nr SET nr.status = true, nr.updatedAt = :updatedAt " +
            "WHERE nr.userId = :userId AND nr.status = false")
    int markAllNotificationsAsRead(@Param("userId") Long userId, @Param("updatedAt") LocalDateTime updatedAt);
}
