package com.chp.chpers.dto;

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
}
