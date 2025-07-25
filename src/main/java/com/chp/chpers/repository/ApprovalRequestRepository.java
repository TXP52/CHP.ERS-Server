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

    /**
     * Lấy danh sách yêu cầu phê duyệt của tôi (là người yêu cầu) trong một dự án cụ thể.
     * Bao gồm các yêu cầu có trạng thái PENDING, APPROVED, REJECTED hoặc CANCELED.
     *
     * @param userId ID người dùng.
     * @param projectId ID dự án.
     * @param status Trạng thái yêu cầu (có thể là null để không lọc theo trạng thái).
     * @param pageable Thông tin phân trang.
     * @return Trang chứa danh sách yêu cầu phê duyệt.
     */
    @Query(value = """
        SELECT * FROM approval_requests ar WHERE ar.requester_id = :userId AND (
            (ar.request_type = 'TASK' AND CAST(ar.payload ->> 'taskId' AS INTEGER) IN (SELECT t.id FROM tasks t WHERE t.projects_id = :projectId))
        )
        AND (:status IS NULL OR ar.status = :status)
        AND (:requestType IS NULL OR ar.request_type = :requestType)
        AND (:searchTerm IS NULL OR LOWER(ar.description) LIKE LOWER(CONCAT('%', :searchTerm, '%')))
        """, nativeQuery = true)
    Page<ApprovalRequestEntity> findMyRequestsByProjectNative(
            @Param("userId") Integer userId,
            @Param("projectId") Integer projectId,
            @Param("status") Integer status,
            @Param("requestType") String requestType,
            @Param("searchTerm") String searchTerm,
            Pageable pageable);

    /**
     * Đếm số lượng yêu cầu phê duyệt của tôi(là người gửi phê duyệt) trong một dự án theo trạng thái.
     * Chỉ đếm các yêu cầu có trạng thái cụ thể.
     *
     * @param userId ID người dùng.
     * @param projectId ID dự án.
     * @param status Trạng thái yêu cầu (có thể là null để không lọc theo trạng thái).
     * @return Số lượng yêu cầu phê duyệt của tôi trong dự án.
     */
    @Query(value = """
        SELECT count(*) FROM approval_requests ar WHERE ar.requester_id = :userId AND (
            (ar.request_type = 'TASK' AND CAST(ar.payload ->> 'taskId' AS INTEGER) IN (SELECT t.id FROM tasks t WHERE t.projects_id = :projectId))
        )
        AND ar.status = :status
        """, nativeQuery = true)
    long countMyRequestsByProjectAndStatusNative(
            @Param("userId") Integer userId,
            @Param("projectId") Integer projectId,
            @Param("status") Integer status
    );

    /**
     * Lấy danh sách yêu cầu phê duyệt của tôi (là người phê duyệt) trong một dự án cụ thể.
     * Bao gồm các yêu cầu có trạng thái PENDING, APPROVED, REJECTED hoặc CANCELED.
     *
     * @param userId ID người dùng.
     * @param roleIds Danh sách ID vai trò của người dùng.
     * @param projectId ID dự án.
     * @param status Trạng thái yêu cầu (có thể là null để không lọc theo trạng thái).
     * @param requestType Loại yêu cầu (có thể là null để không lọc theo loại).
     * @param searchTerm Từ khóa tìm kiếm (có thể là null để không lọc theo từ khóa).
     * @param pageable Thông tin phân trang.
     * @return Trang chứa danh sách yêu cầu phê duyệt.
     */
    @Query(value = """
        SELECT * FROM approval_requests ar
        LEFT JOIN approval_request_assignee_roles arar ON ar.id = arar.approval_request_id
        WHERE
            (ar.request_type = 'TASK' AND CAST(ar.payload ->> 'taskId' AS INTEGER) IN (SELECT t.id FROM tasks t WHERE t.projects_id = :projectId))
        AND
            (ar.assignee_id = :userId OR arar.role_id IN :roleIds)
        AND
            (:status IS NULL OR ar.status = :status)
        AND
            (:requestType IS NULL OR ar.request_type = :requestType)
        AND
            (:searchTerm IS NULL OR (LOWER(ar.requester_username) LIKE LOWER(CONCAT('%', :searchTerm, '%')) OR LOWER(ar.description) LIKE LOWER(CONCAT('%', :searchTerm, '%'))))
        """, nativeQuery = true)
    Page<ApprovalRequestEntity> findApprovalsForMeByProjectNative(
            @Param("userId") Integer userId,
            @Param("roleIds") Set<Integer> roleIds,
            @Param("projectId") Integer projectId,
            @Param("status") Integer status,
            @Param("requestType") String requestType,
            @Param("searchTerm") String searchTerm,
            Pageable pageable
    );


    /**
     * Đếm số lượng yêu cầu phê duyệt đang chờ của tôi(là người phê duyệt) trong một dự án.
     * Chỉ đếm các yêu cầu có trạng thái PENDING (0).
     *
     * @param userId ID người dùng.
     * @param roleIds Danh sách ID vai trò của người dùng.
     * @param projectId ID dự án.
     * @return Số lượng yêu cầu phê duyệt đang chờ.
     */
    @Query(value = """
        SELECT count(DISTINCT ar.id) FROM approval_requests ar
        LEFT JOIN approval_request_assignee_roles arar ON ar.id = arar.approval_request_id
        WHERE
            (ar.request_type = 'TASK' AND CAST(ar.payload ->> 'taskId' AS INTEGER) IN (SELECT t.id FROM tasks t WHERE t.projects_id = :projectId))
        AND
            (ar.assignee_id = :userId OR arar.role_id IN :roleIds)
        AND
            ar.status = 0 -- Luôn đếm PENDING
        """, nativeQuery = true)
    long countPendingRequestsForMeByProjectNative(
            @Param("userId") Integer userId,
            @Param("roleIds") Set<Integer> roleIds,
            @Param("projectId") Integer projectId
    );

    /**
     * Đếm số lượng yêu cầu theo người được giao, trạng thái và dự án.
     *
     * @param assigneeId ID của người được giao.
     * @param status     Trạng thái của yêu cầu.
     * @param projectId  ID của dự án.
     * @return Số lượng yêu cầu phù hợp.
     */
    @Query(value = """
        SELECT COUNT(*) FROM approval_requests ar
        WHERE ar.assignee_id = :assigneeId
        AND ar.status = :status
        AND (
            (ar.request_type = 'TASK' AND CAST(ar.payload ->> 'taskId' AS INTEGER) IN (SELECT t.id FROM tasks t WHERE t.projects_id = :projectId))
        )
    """, nativeQuery = true)
    long countByAssigneeIdAndStatusAndProject(@Param("assigneeId") Integer assigneeId, @Param("status") Integer status, @Param("projectId") Integer projectId);

    /**
     * Lấy tất cả yêu cầu phê duyệt trong một dự án cho quản lý.
     */
    @Query(value = """
        SELECT * FROM approval_requests ar
        WHERE
            (ar.request_type = 'TASK' AND CAST(ar.payload ->> 'taskId' AS INTEGER) IN (SELECT t.id FROM tasks t WHERE t.projects_id = :projectId))
        AND
            (:status IS NULL OR ar.status = :status)
        AND
            (:requestType IS NULL OR ar.request_type = :requestType)
        AND
            (:searchTerm IS NULL OR (LOWER(ar.requester_username) LIKE LOWER(CONCAT('%', :searchTerm, '%')) OR LOWER(ar.description) LIKE LOWER(CONCAT('%', :searchTerm, '%'))))
        """, nativeQuery = true)
    Page<ApprovalRequestEntity> findApprovalsForManagerByProjectNative(
            @Param("projectId") Integer projectId,
            @Param("status") Integer status,
            @Param("requestType") String requestType,
            @Param("searchTerm") String searchTerm,
            Pageable pageable
    );
}