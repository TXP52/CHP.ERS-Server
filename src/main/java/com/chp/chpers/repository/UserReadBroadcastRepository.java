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


}