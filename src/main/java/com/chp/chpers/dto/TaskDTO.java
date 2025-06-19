package com.chp.chpers.dto;

import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

public class TaskDTO {

    @Setter @Getter
    @AllArgsConstructor
    @NoArgsConstructor
    @Builder
    public static class TaskListDTO{
            Integer id;
            String title;
            Integer status;
            String note;
            LocalDate deadline;
            Integer requestStatus;
            LocalDateTime createdAt;
            String createdBy;
            Boolean isDeleted;
            LocalDateTime updatedAt;
            String updatedBy;
            Integer version;
            String assignee;
            String assigner;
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
            String description
    ) {}

}
