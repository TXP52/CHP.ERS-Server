package com.chp.chpers.repository;

import com.chp.chpers.entity.TaskEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface TaskRepository extends JpaRepository<TaskEntity, Integer>, JpaSpecificationExecutor<TaskEntity> {
    @Query("""
    SELECT t, u.username, ui.firstName, ui.lastName, ut.role
    FROM TaskEntity t
    LEFT JOIN FETCH t.parent
    LEFT JOIN UserTaskEntity ut ON t.id = ut.tasks.id
    LEFT JOIN UserEntity u ON ut.users.id = u.id
    LEFT JOIN UserInfoEntity ui ON u.id = ui.user.id
    WHERE t.projects.id = :projectId AND t.isDeleted = false
    AND (:status IS NULL OR t.status = :status)
    AND (:requestStatus IS NULL OR t.requestStatus = :requestStatus)
    """)
    Page<Object[]> searchByProjectWithUsers(
            @Param("projectId") Integer projectId,
            @Param("status") Integer status,
            @Param("requestStatus") Integer requestStatus,
            Pageable pageable
    );

    @Query("""
    SELECT t, u.username, ui.firstName, ui.lastName, ut.role
    FROM TaskEntity t
    LEFT JOIN FETCH t.parent
    LEFT JOIN UserTaskEntity ut ON t.id = ut.tasks.id
    LEFT JOIN UserEntity u ON ut.users.id = u.id
    LEFT JOIN UserInfoEntity ui ON u.id = ui.user.id
    WHERE t.projects.id = :projectId AND t.isDeleted = false
    AND (:keyword IS NULL OR LOWER(t.title) LIKE LOWER(CONCAT('%', :keyword, '%')) OR LOWER(t.note) LIKE LOWER(CONCAT('%', :keyword, '%')))
    AND (:status IS NULL OR t.status = :status)
    AND (:requestStatus IS NULL OR t.requestStatus = :requestStatus)
    """)
    Page<Object[]> searchByProjectWithUsersAndKeyword(
            @Param("projectId") Integer projectId,
            @Param("keyword") String keyword,
            @Param("status") Integer status,
            @Param("requestStatus") Integer requestStatus,
            Pageable pageable
    );

    @Query("""
    SELECT t, u.username, ui.firstName, ui.lastName, ut.role
    FROM TaskEntity t
    LEFT JOIN UserTaskEntity ut ON t.id = ut.tasks.id
    LEFT JOIN UserEntity u ON ut.users.id = u.id
    LEFT JOIN UserInfoEntity ui ON u.id = ui.user.id
    WHERE t.projects.id = :projectId AND t.parent IS NULL AND t.isDeleted = false
    ORDER BY t.position ASC
    """)
    List<Object[]> findParentTasksByProject(@Param("projectId") Integer projectId);

    @Query("""
    SELECT t, u.username, ui.firstName, ui.lastName, ut.role
    FROM TaskEntity t
    LEFT JOIN UserTaskEntity ut ON t.id = ut.tasks.id
    LEFT JOIN UserEntity u ON ut.users.id = u.id
    LEFT JOIN UserInfoEntity ui ON u.id = ui.user.id
    WHERE t.parent.id = :parentId AND t.isDeleted = false
    ORDER BY t.position ASC
    """)
    List<Object[]> findChildTasksByParent(@Param("parentId") Integer parentId);
}
