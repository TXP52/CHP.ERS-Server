// chp-cdc/chp-ers.server/CHP-CDC-CHP-ERS.Server-4ce4e53b7652083ba142842c82dca9343c92b2c2/src/main/java/com/chp/chpers/repository/UserTaskRepository.java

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

    // --- BẮT ĐẦU TỐI ƯU ---

    /**
     * [TỐI ƯU] Xóa một bản ghi user-task cụ thể.
     * @return Số lượng bản ghi đã xóa.
     */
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

    /**
     * [TỐI ƯU] Kiểm tra sự tồn tại của một user với một vai trò cụ thể trong task.
     */
    boolean existsByTasks_IdAndUsers_IdAndRole(Integer taskId, Integer userId,Integer roleId);

    /**
     * [TỐI ƯU] Xóa nhiều user khỏi một vai trò trong task.
     */
    @Modifying
    long deleteByTasks_IdAndUsers_IdInAndRole(Integer taskId, List<Integer> userIds, Integer role);

    @Modifying
    @Query("DELETE FROM UserTaskEntity ut WHERE ut.tasks.id = :taskId")
    void deleteByTasks_Id(@Param("taskId") Integer taskId);

    /**
     * [TỐI ƯU] Kiểm tra xem một user có liên quan đến task không (bất kể vai trò).
     */
    boolean existsByTasks_IdAndUsers_Id(Integer taskId, Integer userId);

}