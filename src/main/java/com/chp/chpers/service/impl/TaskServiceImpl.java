package com.chp.chpers.service.impl;

import com.chp.chpers.common.constant.ErrorEnum;
import com.chp.chpers.common.constant.UserTaskEnum;
import com.chp.chpers.common.exception.APIException;
import com.chp.chpers.dto.TaskDTO;
import com.chp.chpers.entity.*;
import com.chp.chpers.repository.ProjectRepository;
import com.chp.chpers.repository.TaskRepository;
import com.chp.chpers.repository.UserRepository;
import com.chp.chpers.repository.UserTaskRepository;
import com.chp.chpers.service.TaskService;
import com.chp.chpers.util.CommonUtils;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.*;

@Service
@RequiredArgsConstructor
public class TaskServiceImpl implements TaskService {
    private final TaskRepository taskRepository;
    private final UserTaskRepository userTaskRepository;
    private final ProjectRepository projectRepository;
    private final UserRepository userRepository;

    @Override
    public List<TaskDTO.TaskListDTO> listTasksByProject(Integer projectId) {
        List<Object[]> rawResults = taskRepository.findByProjectIdWithUserRoleTask(projectId);

        Map<Integer, TaskDTO.TaskListDTO> taskMap = new LinkedHashMap<>();

        for (Object[] row : rawResults) {
            TaskEntity task = (TaskEntity) row[0];
            String username = (String) row[1];
            String firstName = (String) row[2];
            String lastName = (String) row[3];
            Integer role = (Integer) row[4];

            String fullName = ((firstName != null ? firstName : "") + " " + (lastName != null ? lastName : "")).trim();
            String nameToUse = !fullName.isBlank() ? fullName : username;

            TaskDTO.TaskListDTO dto = taskMap.computeIfAbsent(task.getId(), id -> new TaskDTO.TaskListDTO(
                    task.getId(),
                    task.getTitle(),
                    task.getStatus(),
                    task.getNote(),
                    task.getDeadline() != null ? task.getDeadline() : null,
                    task.getRequestStatus(),
                    task.getCreatedAt() != null ? task.getCreatedAt().atZone(ZoneId.systemDefault()).toLocalDateTime() : null,
                    task.getCreatedBy(),
                    task.getIsDeleted(),
                    task.getUpdatedAt() != null ? task.getUpdatedAt().atZone(ZoneId.systemDefault()).toLocalDateTime() : null,
                    task.getUpdatedBy(),
                    task.getVersion(),
                    null,
                    null
            ));

            if (role != null) {
                if (role == 0) dto.setAssigner(nameToUse);
                else if (role == 1) dto.setAssignee(nameToUse);
            }
        }

        return new ArrayList<>(taskMap.values());
    }


    @Transactional
    @Override
    public TaskDTO.TaskListDTO createTask(TaskDTO.CreateTaskRequest request) {
        ProjectEntity project = projectRepository.findById(request.projectId())
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Không tìm thấy dự ám: " + request.projectId()));

        TaskEntity parent = null;
        if (request.parentId() != null) {
            parent = taskRepository.findById(request.parentId())
                    .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Không tìm thấy Parent TaskId: " + request.parentId()));
        }

        UserEntity assigner = userRepository.findById(request.assignerId())
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Không tìm thấy AssignerId: " + request.assignerId()));

        UserEntity assignee = userRepository.findById(request.assigneeId())
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Không tìm thấy AssigneeId: " + request.assigneeId()));

        TaskEntity task = TaskEntity.builder()
                .parent(parent)
                .projects(project)
                .heading(request.heading())
                .title(request.title())
                .content(request.content())
                .status(request.status())
                .note(request.note())
                .deadline(request.deadline())
                .requestStatus(0)
                .createdAt(LocalDateTime.now())
                .createdBy(CommonUtils.getCurrentUserName())
                .isDeleted(false)
                .version(1)
                .description(request.description())
                .build();

        // Save TaskEntity
        task = taskRepository.save(task);

        userTaskRepository.save(new UserTaskEntity(null, assigner, task, UserTaskEnum.ASSIGNER.getCode()));

        userTaskRepository.save(new UserTaskEntity(null, assignee, task, UserTaskEnum.ASSIGNEE.getCode()));

        return mapToTaskListDTO(task, assigner, assignee);
    }

    @Transactional
    @Override
    public void updateTask(Integer id, TaskDTO.UpdateTaskRequest request) {
        TaskEntity task = taskRepository.findById(id)
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Không tìm thấy công việc: " + id));
        ObjectNode snap = CommonUtils.toTaskSnapshot(task);
        ArrayNode newHistory = CommonUtils.appendHistory(task.getHistory(), snap);
        task.setHistory(newHistory);
        if (request.heading() != null) task.setHeading(request.heading());
        if (request.title() != null) task.setTitle(request.title());
        if (request.content() != null) task.setContent(request.content());
        if (request.status() != null) task.setStatus(request.status());
        if (request.note() != null) task.setNote(request.note());
        if (request.deadline() != null) task.setDeadline(request.deadline());
        if (request.description() != null) task.setDescription(request.description());

        task.setUpdatedAt(LocalDateTime.now());
        task.setUpdatedBy(CommonUtils.getCurrentUserName());

        taskRepository.save(task);

        if (request.assignerId() != null) {
            UserEntity assigner = userRepository.findById(request.assignerId())
                    .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Không tìm thấy AssignerId: " + request.assignerId()));
            userTaskRepository.save(new UserTaskEntity(null, assigner, task, 0));
        }

        if (request.assigneeId() != null) {
            UserEntity assignee = userRepository.findById(request.assigneeId())
                    .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Không tìm thấy AssigneeId: " + request.assigneeId()));
            userTaskRepository.save(new UserTaskEntity(null, assignee, task, 1));
        }
    }

    @Override
    @Transactional
    public void deleteTask(Integer id) {
        TaskEntity task = taskRepository.findById(id)
                .orElseThrow(() -> new APIException(
                        ErrorEnum.RESOURCE_NOT_FOUND,
                        "Không tìm thấy kỹ năng ID " + id
                ));
        task.setIsDeleted(true);
        task.setUpdatedAt(LocalDateTime.now());
        task.setUpdatedBy(CommonUtils.getCurrentUserName());
        taskRepository.save(task);
    }

    // ============= PRIVATE HELPER METHODS =============
    private TaskDTO.TaskListDTO mapToTaskListDTO(TaskEntity task, UserEntity assigner, UserEntity assignee) {
        return TaskDTO.TaskListDTO.builder()
                .id(task.getId())
                .title(task.getTitle())
                .status(task.getStatus())
                .note(task.getNote())
                .deadline(task.getDeadline())
                .requestStatus(task.getRequestStatus())
                .createdAt(task.getCreatedAt())
                .createdBy(task.getCreatedBy())
                .isDeleted(task.getIsDeleted())
                .updatedAt(task.getUpdatedAt())
                .updatedBy(task.getUpdatedBy())
                .version(task.getVersion())
                .assigner(getUserDisplayName(assigner))
                .assignee(getUserDisplayName(assignee))
                .build();
    }
    private String getUserDisplayName(UserEntity user) {
        if (user == null) return null;
        UserInfoEntity info = user.getUserInfo();
        if (info != null) {
            String fullName = ((info.getFirstName() != null ? info.getFirstName() : "") + " " + (info.getLastName() != null ? info.getLastName() : "")).trim();
            if (!fullName.isBlank()) return fullName;
        }
        return user.getUsername();
    }


}
