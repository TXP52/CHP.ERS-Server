package com.chp.chpers.dto;

import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.time.LocalDate;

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
            LocalDate createdAt;
            String createdBy;
            Boolean isDeleted;
            LocalDate updatedAt;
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
            @NotNull(message = "Người được giao không được để trống")
            Integer assigneeId,
            @NotNull(message = "Người giao việc không được để trống")
            Integer assignerId,
            String description
    ) {}
}
