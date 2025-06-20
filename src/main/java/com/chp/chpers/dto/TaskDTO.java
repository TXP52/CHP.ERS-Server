package com.chp.chpers.dto;

import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public class TaskDTO {

    @Setter @Getter
    @AllArgsConstructor
    @NoArgsConstructor
    @Builder
    public static class TaskListDTO{
            Integer id;
            String title;
            String status;
            String note;
            Integer heading;
            LocalDate deadline;
            String requestStatus;
            LocalDateTime createdAt;
            String createdBy;
            LocalDateTime updatedAt;
            String updatedBy;
            Integer version;
            String approver;
            String assignee;
            List<TaskListDTO> subTasks;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class TaskSearchRequest {
        @NotNull(message = "ID dự án không được để trống")
        private Integer projectId;

        private String keyword;         // Tìm theo title, note, createdBy
        private Integer status;         // Mã trạng thái
        private Integer requestStatus;  // Mã trạng thái phê duyệt


        @Builder.Default
        private int page = 0;           // Trang mặc định
        @Builder.Default
        private int size = 20;          // Kích thước mặc định
        @Builder.Default
        private String sortBy = "heading";     // Trường sắp xếp mặc định
        @Builder.Default
        private String sortDirection = "ASC";  // Thứ tự sắp xếp
    }
    public record CreateTaskRequest(
            Integer parentId,
            @NotNull(message = "ID dự án không được để trống")
            Integer projectId,
            @NotNull(message = "Heading không được để trống")
            Integer heading,
            @NotBlank(message = "Tiêu đề không được để trống")
            String title,
            String content,
            @NotNull(message = "Trạng thái không được để trống")
            Integer status,
            String note,
            @FutureOrPresent(message = "Hạn hoàn thành phải là ngày hiện tại hoặc tương lai")
            LocalDate deadline,
            Integer assigneeId,
            Integer assignerId,
            Integer approverId,
            List<Integer> observerIds,
            String description
    ) {}
    public record UpdateTaskRequest(
            @NotNull(message = "Heading không được để trống")
            Integer heading,
            @NotBlank(message = "Tiêu đề không được để trống")
            String title,
            String content,
            @NotNull(message = "Trạng thái không được để trống")
            Integer status,
            String note,
            @FutureOrPresent(message = "Hạn hoàn thành phải là ngày hiện tại hoặc tương lai")
            LocalDate deadline,
            Integer assigneeId,
            Integer assignerId,
            Integer approverId,
            List<Integer> observerIds,
            String description
    ) {}

}
