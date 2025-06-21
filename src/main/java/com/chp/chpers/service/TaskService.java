package com.chp.chpers.service;

import com.chp.chpers.dto.TaskDTO;
import com.chp.chpers.model.PaginatedResponse;
import jakarta.transaction.Transactional;

import java.util.List;

public interface TaskService {
    PaginatedResponse<TaskDTO.TaskListDTO> listTasksByProject(TaskDTO.TaskSearchRequest request);
    PaginatedResponse<TaskDTO.TaskListByUserDTO> listTasksByUser(TaskDTO.TaskListByUserSearchRequest request);
    void updateTask(Integer id, TaskDTO.UpdateTaskRequest request);
    TaskDTO.TaskListDTO createTask(TaskDTO.CreateTaskRequest request);
    void deleteTask(Integer id);
}
