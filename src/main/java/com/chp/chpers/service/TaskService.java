package com.chp.chpers.service;

import com.chp.chpers.dto.TaskDTO;

import java.util.List;

public interface TaskService {
    List<TaskDTO.TaskListDTO> listTasksByProject(Integer projectId);
}
