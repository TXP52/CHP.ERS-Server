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
import java.util.Optional;
import java.util.Set;

public interface TaskRepository extends JpaRepository<TaskEntity, Integer>, JpaSpecificationExecutor<TaskEntity> {
    // Tìm task cha có position lớn nhất trong dự án
    Optional<TaskEntity> findTopByProjectsIdAndParentIsNullAndIsDeletedFalseOrderByPositionDesc(Integer projectId);
    // Tìm task con có position lớn nhất trong task cha
    Optional<TaskEntity> findTopByParentIdAndIsDeletedFalseOrderByPositionDesc(Integer parentId);

    /**
     * Lấy danh sách các task con chưa bị xóa của một parent, sắp xếp theo position.
     * Dùng cho việc duyệt cây đệ quy khi cập nhật heading.
     */
    List<TaskEntity> findByParentIdAndIsDeletedFalseOrderByPositionAsc(Integer parentId);

    /**
     * Từ một danh sách các Task ID, trả về một Set chứa các ID là cha của ít nhất một task khác.
     * @param parentIds Danh sách các ID cần kiểm tra.
     * @return Set các ID có task con.
     */
    @Query("SELECT DISTINCT t.parent.id FROM TaskEntity t WHERE t.parent.id IN :parentIds AND t.isDeleted = false")
    Set<Integer> findParentIdsWithChildren(@Param("parentIds") List<Integer> parentIds);

    long countByParentIdAndIsDeletedFalse(Integer parentId);

    long countByParentIdAndIsDeletedFalseAndStatus(Integer parentId, Integer status);

    /**
     * Query tối ưu để lấy số lượng task con (tổng và đã hoàn thành) cho một danh sách các task cha.
     * @param parentIds Danh sách ID của các task cha.
     * @return Một danh sách các mảng Object, mỗi mảng chứa [parentId, status, count].
     */
    @Query("""
        SELECT t.parent.id, t.status, COUNT(t.id)
        FROM TaskEntity t
        WHERE t.parent.id IN :parentIds AND t.isDeleted = false
        GROUP BY t.parent.id, t.status
    """)
    List<Object[]> getSubTaskCountsForParents(@Param("parentIds") List<Integer> parentIds);

    /**
     * Đếm số lượng task theo từng trạng thái cho một dự án cụ thể.
     * Trả về một danh sách các mảng Object, mỗi mảng chứa: [status, count].
     */
    @Query("""
        SELECT t.status, COUNT(t.id)
        FROM TaskEntity t
        WHERE t.projects.id = :projectId AND t.isDeleted = false
        GROUP BY t.status
    """)
    List<Object[]> countTasksByStatusForProject(@Param("projectId") Integer projectId);

    /**
     * Đếm số lượng task đã quá hạn (deadline < now) và chưa ở trạng thái 'COMPLETED'.
     */
    @Query("""
        SELECT COUNT(t.id)
        FROM TaskEntity t
        WHERE t.projects.id = :projectId
          AND t.isDeleted = false
          AND t.deadline < :now
          AND t.status <> :completedStatusCode
    """)
    long countOverdueTasks(@Param("projectId") Integer projectId, @Param("completedStatusCode") Integer completedStatusCode, @Param("now") LocalDate now);

    /**
     * Tìm tất cả các task đã quá hạn và có trạng thái có thể cập nhật
     * (không phải là COMPLETED hoặc ON_HOLD).
     */
    @Query("""
        SELECT t FROM TaskEntity t
        WHERE t.isDeleted = false
          AND t.deadline < :today
          AND t.status NOT IN :excludedStatuses
    """)
    List<TaskEntity> findUpdatableOverdueTasks(
            @Param("today") LocalDate today,
            @Param("excludedStatuses") List<Integer> excludedStatuses
    );

    Optional<TaskEntity> findTopByProjectsIdOrderByTaskKeyDesc(Integer projectId);

    /**
     * TÌM KIẾM MỘT TASK VÀ TẢI ĐẦY ĐỦ CÁC THÔNG TIN LIÊN QUAN TRONG MỘT TRUY VẤN
     * Sử dụng LEFT JOIN FETCH để đảm bảo task vẫn được trả về ngay cả khi không có user nào được gán.
     * @return Optional chứa TaskEntity với các collection đã được khởi tạo.
     */
    @Query("SELECT DISTINCT t FROM TaskEntity t " +
            "LEFT JOIN FETCH t.userTasks ut " +
            "LEFT JOIN FETCH ut.users u " +
            "LEFT JOIN FETCH u.userInfo " +
            "WHERE t.id = :taskId")
    Optional<TaskEntity> findByIdWithDetails(@Param("taskId") Integer taskId);

    /**
     * Lấy danh sách các task con đã bị xóa của một parent, sắp xếp theo position.
     * Dùng cho việc khôi phục cây công việc đệ quy.
     */
    List<TaskEntity> findByParentIdAndIsDeletedTrueOrderByPositionAsc(Integer parentId);

    /**
     * Tải đầy đủ thông tin chi tiết cho một danh sách các Task ID.
     * @param taskIds Danh sách ID của các task cần tải.
     * @return List các TaskEntity với các collection đã được fetch.
     */
    @Query("SELECT DISTINCT t FROM TaskEntity t " +
            "LEFT JOIN FETCH t.userTasks ut " +
            "LEFT JOIN FETCH ut.users u " +
            "LEFT JOIN FETCH u.userInfo " +
            "WHERE t.id IN :taskIds")
    List<TaskEntity> findAllByIdWithDetails(@Param("taskIds") List<Integer> taskIds);

    @Query("""
        SELECT t.projects.id, COUNT(t.id)
        FROM TaskEntity t
        JOIN t.userTasks ut
        WHERE ut.users.id = :userId
          AND t.projects.id IN :projectIds
          AND t.status IN :statuses
          AND t.isDeleted = false
        GROUP BY t.projects.id
    """)
    List<Object[]> countActiveTasksForUserByProject(
            @Param("userId") Integer userId,
            @Param("projectIds") List<Integer> projectIds,
            @Param("statuses") List<Integer> statuses
    );

    @Query("""
        SELECT COUNT(t.id)
        FROM TaskEntity t
        JOIN t.userTasks ut
        WHERE ut.users.id = :userId
          AND t.status IN :statuses
          AND t.isDeleted = false
    """)
    long countTasksForUserByStatuses(
            @Param("userId") Integer userId,
            @Param("statuses") List<Integer> statuses
    );

    /**
     * Đếm số lượng công việc của một người dùng, nhóm theo trạng thái.
     * Nếu statuses là null, sẽ đếm tất cả các trạng thái.
     */
    @Query("""
        SELECT t.status, COUNT(t.id)
        FROM TaskEntity t
        JOIN t.userTasks ut
        WHERE ut.users.id = :userId
          AND (:statuses IS NULL OR t.status IN :statuses)
          AND t.isDeleted = false
        GROUP BY t.status
    """)
    List<Object[]> countTasksForUserByStatuses2(
            @Param("userId") Integer userId,
            @Param("statuses") List<Integer> statuses
    );


}