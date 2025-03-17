package com.chp.chpers.repository;

import com.chp.chpers.dto.notification.NotificationListResponse;
import com.chp.chpers.entity.NotificationEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface NotificationRepository extends JpaRepository<NotificationEntity, Long>, JpaSpecificationExecutor<NotificationEntity> {
    long countByType(Integer type);


    @Query("SELECT new com.chp.chpers.dto.notification.NotificationListResponse(" +
            "n.id, n.title, n.content, n.link, MIN(nr.status), n.type, n.created) " +
            "FROM NotificationEntity n " +
            "JOIN NotificationRecipientEntity nr ON n.id = nr.notificationId " +
            "WHERE nr.userId = :id AND n.is_deleted = false " +
            "AND (:type IS NULL OR n.type = :type) " +
            "AND (:unread IS NULL OR ((:unread = true AND nr.status = false) OR (:unread = false AND nr.status = true))) " +
            "GROUP BY n.id, n.title, n.content, n.link, n.created " +
            "ORDER BY MIN(nr.status) ASC, n.created DESC")
    Page<NotificationListResponse> findAllByUserIdAndFilter(@Param("id") Long id,
                                                            @Param("type") Integer type,
                                                            @Param("unread") Boolean unread,
                                                            Pageable pageable);


}

