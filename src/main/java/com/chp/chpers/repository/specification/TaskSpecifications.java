package com.chp.chpers.repository.specification;

import com.chp.chpers.entity.TaskEntity;
import com.chp.chpers.entity.UserEntity;
import com.chp.chpers.entity.UserTaskEntity;
import jakarta.persistence.criteria.*;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.CollectionUtils;

import java.time.LocalDate;
import java.util.List;

public final class TaskSpecifications {
    /**
     * Trả về Specification để lọc task thuộc về một dự án cụ thể.
     */
    public static Specification<TaskEntity> byProjectId(Integer projectId) {
        return (root, query, cb) -> {
            if (projectId == null) {
                return null; // Không thêm điều kiện nếu projectId là null
            }
            // Join đến ProjectEntity và so sánh ID
            return cb.equal(root.get("projects").get("id"), projectId);
        };
    }
    /**
     * Trả về Specification để lọc task theo danh sách người thực hiện.
     */
    public static Specification<TaskEntity> hasAssigneeIn(List<Integer> userIds) {
        return (root, query, cb) -> {
            if (CollectionUtils.isEmpty(userIds)) {
                return null; // Không thêm điều kiện nếu danh sách rỗng
            }
            Join<TaskEntity, UserTaskEntity> userTaskJoin = root.join("userTasks", JoinType.INNER);
            Join<UserTaskEntity, UserEntity> userJoin = userTaskJoin.join("users", JoinType.INNER);
            query.distinct(true); // Cần distinct vì có join
            return userJoin.get("id").in(userIds);
        };
    }

    /**
     * Trả về Specification để lọc task có deadline trong một khoảng thời gian.
     */
    public static Specification<TaskEntity> deadlineBetween(LocalDate from, LocalDate to) {
        return (root, query, cb) -> {
            if (from != null && to != null) {
                return cb.between(root.get("deadline"), from, to);
            } else if (from != null) {
                return cb.greaterThanOrEqualTo(root.get("deadline"), from);
            } else if (to != null) {
                return cb.lessThanOrEqualTo(root.get("deadline"), to);
            }
            return null; // Không thêm điều kiện nếu không có ngày nào
        };
    }

    /**
     * Trả về Specification để lọc task theo danh sách trạng thái.
     */
    public static Specification<TaskEntity> hasStatusIn(List<Integer> statuses) {
        return (root, query, cb) -> {
            if (CollectionUtils.isEmpty(statuses)) {
                return null; // Không thêm điều kiện nếu danh sách rỗng
            }
            return root.get("status").in(statuses);
        };
    }

    /**
     * Trả về Specification để lọc các task chưa bị xóa.
     */
    public static Specification<TaskEntity> isNotDeleted() {
        return (root, query, cb) -> cb.isFalse(root.get("isDeleted"));
    }
}