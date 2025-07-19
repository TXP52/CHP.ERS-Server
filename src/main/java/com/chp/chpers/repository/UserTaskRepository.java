package com.chp.chpers.repository;

import com.chp.chpers.entity.UserTaskEntity;
import jakarta.validation.constraints.NotNull;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface UserTaskRepository extends JpaRepository<UserTaskEntity, Integer>, JpaSpecificationExecutor<UserTaskEntity> {
    @Query("SELECT ut FROM UserTaskEntity ut JOIN FETCH ut.users WHERE ut.tasks.id = :taskId")
    List<UserTaskEntity> findByTasks_Id(@Param("taskId") Integer taskId);

    @Query("""
        SELECT ut FROM UserTaskEntity ut
        JOIN FETCH ut.users u
        LEFT JOIN FETCH u.userInfo
        WHERE ut.tasks.id IN :taskIds
    """)
    List<UserTaskEntity> findByTasks_IdIn(@Param("taskIds") List<Integer> taskIds);


    @Query("""
        SELECT distinct t, p.name, ut.role, u.username, ui.firstName, ui.lastName, p.code, u.avatarUrl
        FROM UserTaskEntity ut
        JOIN ut.tasks t
        JOIN t.projects p
        JOIN ut.users u
        LEFT JOIN UserInfoEntity ui ON u.id = ui.user.id
        WHERE ut.users.id = :userId AND t.isDeleted = false
        AND (:status IS NULL OR t.status = :status)
        AND (:requestStatus IS NULL OR t.requestStatus = :requestStatus)
        """)
    Page<Object[]> findTasksByUserId(
            @Param("userId") Integer userId,
            @Param("keyword") String keyword,
            @Param("status") Integer status,
            @Param("requestStatus") Integer requestStatus,
            Pageable pageable
    );

    @Modifying
    long deleteByTasks_IdAndUsers_IdAndRole(Integer taskId, Integer userId, Integer role);

    /**
     * Đếm số lượng task mỗi người dùng nắm giữ trong một dự án.
     * Chỉ đếm các task chưa bị xóa.
     * @param projectId ID của dự án.
     * @param userIds Danh sách ID các thành viên trong dự án.
     * @return Danh sách các mảng Object, mỗi mảng chứa [userId, taskCount].
     */
    @Query("""
        SELECT ut.users.id, COUNT(DISTINCT ut.tasks.id)
        FROM UserTaskEntity ut
        WHERE ut.tasks.projects.id = :projectId
          AND ut.users.id IN :userIds
          AND ut.tasks.isDeleted = false
        GROUP BY ut.users.id
    """)
    List<Object[]> countTasksPerUserInProject(@Param("projectId") Integer projectId, @Param("userIds") List<Integer> userIds);

    boolean existsByTasks_IdAndUsers_IdAndRole(Integer taskId, Integer userId,Integer roleId);

    @Modifying
    long deleteByTasks_IdAndUsers_IdInAndRole(Integer taskId, List<Integer> userIds, Integer role);

    @Modifying
    @Query("DELETE FROM UserTaskEntity ut WHERE ut.tasks.id = :taskId")
    void deleteByTasks_Id(@Param("taskId") Integer taskId);

    boolean existsByTasks_IdAndUsers_Id(Integer taskId, Integer userId);

}