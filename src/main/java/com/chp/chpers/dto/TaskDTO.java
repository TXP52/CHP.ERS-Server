package com.chp.chpers.dto;

import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public class TaskDTO {

    // DTO for update 1 phần thông tin công việc
    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class UpdateTaskPartInformationRequest {
        private LocalDate startDate;
        private Integer status;
        private LocalDate deadline;
        private String note;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class TaskListByProjectDTO {
        private Integer id;
        private String key;
        private String title;
        private String status;
        private String note;
        private Integer heading;
        private Integer totalSubTasks;
        private Integer completedSubTasks;
        private LocalDate startDate;
        private LocalDate deadline;
        private String requestStatus;
        private LocalDateTime createdAt;
        private String createdBy;
        private LocalDateTime updatedAt;
        private String updatedBy;
        private Integer version;
        private Double position;
        private String projectName;
        private Boolean isDeleted;
        private List<UserRelatedDTO> relatedUsers;
        private Boolean hasChildren;
    }

    // DTO chi tiết công việc
    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class TaskDetailDTO {
        private Integer id;
        private String key;
        private Integer parentId;
        private Integer projectId;
        private Integer heading;
        private Integer totalSubTasks;
        private Integer completedSubTasks;
        private String title;
        private String content;
        private String status;
        private String note;
        private LocalDate startDate;
        private LocalDate deadline;
        private String requestStatus;
        private String description;
        private Boolean isDeleted;
        private Double position;
        private LocalDateTime createdAt;
        private String createdBy;
        private LocalDateTime updatedAt;
        private String updatedBy;
        private Integer version;
        private List<UserRelatedDTO> relatedUsers;
        private List<TaskBreadcrumbItem> breadcrumbs;
    }
    // Bổ sung một record đơn giản cho breadcrumb
    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class TaskBreadcrumbItem {
        private Integer id;
        private String key;
        private String title;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class TaskListByUserDTO {
        private Integer id;
        private String title;
        private String key;
        private String status;
        private Integer heading;
        private LocalDate deadline;
        private String requestStatus;
        private LocalDateTime createdAt;
        private String createdBy;
        private String projectName;
        private Integer projectId; // Bổ sung trường projectId
        private List<UserRelatedDTO> relatedUsers;
    }

    // DTO for user-related information in tasks
    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class UserRelatedDTO {
        private Integer userId;
        private String username;
        private String fullName;
        private Integer role;
        private String roleName;
        private String avatarUrl;
    }


    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class TaskListByUserSearchRequest {
        @Builder.Default
        private Integer taskRole = 1;
        private String keyword;

        @Builder.Default
        private int page = 0;
        @Builder.Default
        private int size = 20;
        @Builder.Default
        private String sortBy = "deadline";
        @Builder.Default
        private String sortDirection = "ASC";
    }

    // =========== Create Task Request ===========
    public record CreateTaskRequest(
            LocalDate startDate,
            Integer parentId,
            Integer projectId,
            String title,
            String content,
            Integer status,
            String note,
            LocalDate deadline,
            List<Integer> assigneeId,
            List<Integer> assignerId,
            List<Integer> approverId,
            List<Integer> observerIds,
            String description
    ) {
        public boolean isDeadlineValid() {
            if (deadline == null) {
                return true; // Deadline là tùy chọn
            }
            LocalDate today = LocalDate.now();
            boolean isFutureOrPresent = !deadline.isBefore(today);
            boolean isAfterStartDate = startDate == null || !deadline.isBefore(startDate);
            return isFutureOrPresent && isAfterStartDate;
        }
    }

    // =========== Update Task Request ===========
    public record UpdateTaskRequest(
            String title,
            String content,
            String note,
            LocalDate startDate,
            LocalDate deadline,
            List<Integer> assigneeIds,
            List<Integer> assignerIds,
            List<Integer> approverIds,
            List<Integer> observerIds,
            String description
    ) {
        public boolean isDeadlineValid() {
            if (deadline == null) {
                return true;
            }
            // Chỉ cần kiểm tra so với ngày bắt đầu
            return startDate == null || !deadline.isBefore(startDate);
        }
    }

    // =========== Update Task Position Request ===========
    public record AssignUserToTaskRequest(
            @NotNull(message = "Task ID không được để trống")
            Integer taskId,

            @NotEmpty(message = "User ID không được để trống")
            List<@NotNull Integer> userIds,

            @NotNull(message = "Role không được để trống (0: Approver, 1: Assignee, 2: Assigner, 3: Observer)")
            Integer role
    ) {}

    // =========== Update Task Position Request ===========
    public record UpdateTaskPositionRequest(
            @NotNull Integer taskId,
            @NotNull Double newPosition
    ) {}

    // ========== Update Task Structure Request ===========
    public record UpdateTaskStructureRequest(
            @NotNull Integer newParentId,
            @NotNull Double newPosition
    ) {}

    // =========== Task Filter Request ===========
    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class TaskFilterRequest {
        private Integer projectId;

        private List<Integer> taskRoleCodes;
        private List<Integer> involvedUserIds;
        private LocalDate deadlineFrom;
        private LocalDate deadlineTo;
        private List<Integer> statuses;

        // --- Phân trang và Sắp xếp ---
        @Builder.Default
        private int page = 0;
        @Builder.Default
        private int size = 10;
        @Builder.Default
        private String sortBy = "createdAt";
        @Builder.Default
        private String sortDir = "desc";     // Mặc định mới nhất lên đầu
    }

    // =========== Update Task Status Request ===========
    public record UpdateTaskStatusRequest(
            @NotNull(message = "Trạng thái mới không được để trống")
            Integer newStatus
    ) {}

    public record UpdateTaskNoteRequest(
            @NotBlank(message = "Nội dung ghi chú không được để trống")
            String note
    ) {}

}