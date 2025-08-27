package com.chp.chpers.service;

import com.chp.chpers.dto.TaskDTO;
import com.chp.chpers.model.PaginatedResponse;
import jakarta.transaction.Transactional;

import java.util.List;

public interface TaskService {

    PaginatedResponse<TaskDTO.TaskListByUserDTO> listTasksByUser(TaskDTO.TaskListByUserSearchRequest request);

    void updateTask(Integer id, TaskDTO.UpdateTaskRequest request);

    TaskDTO.TaskDetailDTO createTask(TaskDTO.CreateTaskRequest request);

    void deleteTask(Integer id);

    List<TaskDTO.TaskListByProjectDTO> getParentTasksByProject(Integer projectId, String search);

    List<TaskDTO.TaskListByProjectDTO> getChildTasks(Integer parentId, String search);

    TaskDTO.TaskDetailDTO getTaskDetail(Integer taskId);

    void assignUserToTask(TaskDTO.AssignUserToTaskRequest request);

    void removeUserFromTask(TaskDTO.AssignUserToTaskRequest request);

    void restoreTask(Integer id);

    void updateTaskPosition(List<TaskDTO.UpdateTaskPositionRequest> requests);

    void updateTaskStructure(Integer taskId, TaskDTO.UpdateTaskStructureRequest request);

    void updateTaskHeading(Integer taskId, Integer heading);

    void updateTaskPartInformation(Integer taskId, TaskDTO.UpdateTaskPartInformationRequest request);

    PaginatedResponse<TaskDTO.TaskListByProjectDTO> filterTasks(TaskDTO.TaskFilterRequest filter);

    void updateTaskStatus(Integer taskId, TaskDTO.UpdateTaskStatusRequest request);

    void updateTaskNote(Integer taskId, TaskDTO.UpdateTaskNoteRequest request);

    void revertTaskStatusToAssigned(Integer taskId);

    PaginatedResponse<TaskDTO.TaskListByUserDTO> listTasks(TaskDTO.TaskListByUserSearchRequest request, Integer userId);


}