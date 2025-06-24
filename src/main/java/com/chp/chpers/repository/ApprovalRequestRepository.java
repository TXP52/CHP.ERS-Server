package com.chp.chpers.repository;

import com.chp.chpers.entity.ApprovalRequestEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Set;

public interface ApprovalRequestRepository extends JpaRepository<ApprovalRequestEntity, Long>, JpaSpecificationExecutor<ApprovalRequestEntity> {

    /**
     * Tìm các yêu cầu đang chờ xử lý mà người dùng có quyền duyệt.
     * Một người dùng có quyền duyệt nếu:
     * 1. Họ được gán trực tiếp qua assigneeId.
     * 2. Họ có một trong các vai trò (Role) được gán cho yêu cầu đó.
     */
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
    // ------------------------------------
}