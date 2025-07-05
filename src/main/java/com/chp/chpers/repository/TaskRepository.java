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
}
