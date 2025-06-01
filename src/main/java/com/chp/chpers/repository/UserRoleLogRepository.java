package com.chp.chpers.repository;

import com.chp.chpers.entity.log.UserRoleLogEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface UserRoleLogRepository extends JpaRepository<UserRoleLogEntity, Long> {
    /**
     * Lấy tất cả bản ghi log của một user theo userId, sắp xếp theo thời gian giảm dần.
     */
    List<UserRoleLogEntity> findByUserIdOrderByChangedAtDesc(Integer userId);

    /**
     * Nếu cần, có thể thêm method lấy theo roleId, hoặc không truyền tham số, sẽ trả tất cả.
     */
    List<UserRoleLogEntity> findAllByOrderByChangedAtDesc();
}
