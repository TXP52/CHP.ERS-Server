package com.chp.chpers.repository;

import com.chp.chpers.entity.TaskEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface TaskRepository extends JpaRepository<TaskEntity, Integer> {
    @Query("SELECT t, u.username, ui.firstName, ui.lastName, ut.role \n" +
            "    FROM TaskEntity t\n" +
            "    LEFT JOIN FETCH t.parent " +
            "    LEFT JOIN UserTaskEntity ut ON t.id = ut.tasks.id\n" +
            "    LEFT JOIN UserEntity u ON ut.users.id = u.id\n" +
            "    LEFT JOIN UserInfoEntity ui ON u.id = ui.user.id\n" +
            "    WHERE t.projects.id = :projectId AND t.isDeleted = false" )
    List<Object[]> findByProjectIdWithUserRoleTask(Integer projectId);
}
