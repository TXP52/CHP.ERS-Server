package com.chp.chpers.service.impl;

import com.chp.chpers.dto.TaskDTO;
import com.chp.chpers.entity.TaskEntity;
import com.chp.chpers.entity.UserTaskEntity;
import com.chp.chpers.repository.TaskRepository;
import com.chp.chpers.repository.UserTaskRepository;
import com.chp.chpers.service.TaskService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.ZoneId;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class TaskServiceImpl implements TaskService {
    private final TaskRepository taskRepository;
    private final UserTaskRepository userTaskRepository;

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
                    task.getDeadline() != null ? task.getDeadline().atZone(ZoneId.systemDefault()).toLocalDate() : null,
                    task.getRequestStatus(),
                    task.getCreatedAt() != null ? task.getCreatedAt().atZone(ZoneId.systemDefault()).toLocalDate() : null,
                    task.getCreatedBy(),
                    task.getIsDeleted(),
                    task.getUpdatedAt() != null ? task.getUpdatedAt().atZone(ZoneId.systemDefault()).toLocalDate() : null,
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


}
