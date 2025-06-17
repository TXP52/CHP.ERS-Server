package com.chp.chpers.repository;

import com.chp.chpers.entity.UserTaskEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface UserTaskRepository extends JpaRepository<UserTaskEntity, Integer> {
    List<UserTaskEntity> findByTasks_Id(Integer taskId);
}
