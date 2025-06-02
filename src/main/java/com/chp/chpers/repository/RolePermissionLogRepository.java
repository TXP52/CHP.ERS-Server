package com.chp.chpers.repository;

import com.chp.chpers.entity.log.RolePermissionLogEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface RolePermissionLogRepository extends JpaRepository<RolePermissionLogEntity, Long> {
    /**
     * Lấy tất cả bản ghi log của một role theo roleId, sắp xếp theo thời gian giảm dần.
     */
    List<RolePermissionLogEntity> findByRoleIdOrderByChangedAtDesc(Integer roleId);

    /**
     * Nếu cần, có thể thêm method lấy theo permissionId, hoặc trả về tất cả.
     */
    List<RolePermissionLogEntity> findAllByOrderByChangedAtDesc();
}
