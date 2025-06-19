package com.chp.chpers.repository;

import com.chp.chpers.entity.NotificationTemplateEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface NotificationTemplateRepository extends JpaRepository<NotificationTemplateEntity, Integer> {
    List<NotificationTemplateEntity> findByEventTypeAndIsActiveTrue(String eventType);
}