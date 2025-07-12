package com.chp.chpers.repository;

import com.chp.chpers.entity.ProjectEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface ProjectRepository extends JpaRepository<ProjectEntity, Integer>, JpaSpecificationExecutor<ProjectEntity> {
    //Lấy tất cả dự án chưa xóa
    List<ProjectEntity> findByIsDeletedFalse();

    //Lấy dự án theo id và chưa xóa
    ProjectEntity findByIdAndIsDeletedFalse(Integer id);

    List<ProjectEntity> findByCodeStartingWith(String prefix);

    //Lấy danh sách dự án con theo id của dự án cha
    List<ProjectEntity> findByParent_IdAndIsDeletedFalse(Integer parentId);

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
}
