package com.chp.chpers.repository;

import com.chp.chpers.entity.UserReadBroadcastEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserReadBroadcastRepository extends JpaRepository<UserReadBroadcastEntity, UserReadBroadcastEntity.UserReadBroadcastId> {
    long countByUserId(Integer userId);

}
