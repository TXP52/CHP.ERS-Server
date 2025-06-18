package com.chp.chpers.service;

import com.chp.chpers.dto.TaskDTO;
import jakarta.transaction.Transactional;

import java.util.List;

public interface TaskService {
    List<TaskDTO.TaskListDTO> listTasksByProject(Integer projectId);

    TaskDTO.TaskListDTO createTask(TaskDTO.CreateTaskRequest request);
}
