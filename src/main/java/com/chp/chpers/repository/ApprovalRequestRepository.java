package com.chp.chpers.repository;

import com.chp.chpers.entity.ApprovalRequestEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Optional;
import java.util.Set;

public interface ApprovalRequestRepository extends JpaRepository<ApprovalRequestEntity, Long>, JpaSpecificationExecutor<ApprovalRequestEntity> {

    // ... (phương thức findPendingRequestsForUser giữ nguyên) ...
    @Query("""
        SELECT DISTINCT ar FROM ApprovalRequestEntity ar
        LEFT JOIN ar.assigneeRoles role
        WHERE ar.status = :status AND (ar.assigneeId = :userId OR role.id IN :roleIds)
    """)
    Page<ApprovalRequestEntity> findPendingRequestsForUser(
            @Param("userId") Integer userId,
            @Param("roleIds") Set<Integer> roleIds,
            @Param("status") Integer status,
            Pageable pageable
    );


    // <<< SỬA LẠI PHƯƠNG THỨC NÀY >>>
    @Query("""
        SELECT ar FROM ApprovalRequestEntity ar 
        LEFT JOIN FETCH ar.assigneeRoles roles
        LEFT JOIN FETCH roles.users
        WHERE ar.id = :id
    """)
    Optional<ApprovalRequestEntity> findByIdWithAssigneeRoles(@Param("id") Long id);

    @Query(value = """
        SELECT * FROM approval_requests ar WHERE ar.requester_id = :userId AND (
            (ar.request_type = 'TASK' AND CAST(ar.payload ->> 'taskId' AS INTEGER) IN (SELECT t.id FROM tasks t WHERE t.projects_id = :projectId))
        )
        AND (:status IS NULL OR ar.status = :status)
        """,
            countQuery = """
        SELECT count(*) FROM approval_requests ar WHERE ar.requester_id = :userId AND (
            (ar.request_type = 'TASK' AND CAST(ar.payload ->> 'taskId' AS INTEGER) IN (SELECT t.id FROM tasks t WHERE t.projects_id = :projectId))
        )
        AND (:status IS NULL OR ar.status = :status)
        """, nativeQuery = true)
    Page<ApprovalRequestEntity> findMyRequestsByProjectNative(
            @Param("userId") Integer userId,
            @Param("projectId") Integer projectId,
            @Param("status") Integer status,
            Pageable pageable);
}