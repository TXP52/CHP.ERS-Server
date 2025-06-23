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

    // Query để lấy các yêu cầu mà một user có thể hành động
    @Query("SELECT ar FROM ApprovalRequestEntity ar WHERE ar.status = :status AND (ar.assigneeId = :userId OR ar.assigneeRoleId IN :roleIds)")
    Page<ApprovalRequestEntity> findPendingRequestsForUser(
            @Param("userId") Integer userId,
            @Param("roleIds") Set<Integer> roleIds,
            @Param("status") Integer status,
            Pageable pageable
    );
}