package com.chp.chpers.service.impl;

import com.chp.chpers.common.constant.ErrorEnum;
import com.chp.chpers.common.constant.TaskEnum;
import com.chp.chpers.common.constant.UserTaskEnum;
import com.chp.chpers.common.exception.APIException;
import com.chp.chpers.dto.TaskDTO;
import com.chp.chpers.entity.*;
import com.chp.chpers.model.PaginatedResponse;
import com.chp.chpers.repository.ProjectRepository;
import com.chp.chpers.repository.TaskRepository;
import com.chp.chpers.repository.UserRepository;
import com.chp.chpers.repository.UserTaskRepository;
import com.chp.chpers.service.TaskService;
import com.chp.chpers.util.CommonUtils;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Predicate;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class TaskServiceImpl implements TaskService {
    private final TaskRepository taskRepository;
    private final UserTaskRepository userTaskRepository;
    private final ProjectRepository projectRepository;
    private final UserRepository userRepository;

    @Override
    public List<TaskDTO.TaskListByProjectDTO> getTopLevelTasksByProject(Integer projectId, String search) {
        Specification<TaskEntity> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.isNull(root.get("parent")));
            predicates.add(cb.equal(root.get("isDeleted"), false));

            if (StringUtils.hasText(search)) {
                String likePattern = "%" + search.toLowerCase() + "%";
                Predicate titlePredicate = cb.like(cb.lower(root.get("title")), likePattern);
                predicates.add(cb.or(titlePredicate));
            }
            // Ensure distinct results if joins cause duplicates
            query.distinct(true);
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        Sort sort = Sort.by(Sort.Direction.ASC, "position");
        List<TaskEntity> tasks = taskRepository.findAll(spec, sort);

        return convertTasksToDtoList(tasks);
    }

    @Override
    public List<TaskDTO.TaskListByProjectDTO> getChildTasks(Integer parentId, String search) {
        Specification<TaskEntity> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("parent").get("id"), parentId));
            predicates.add(cb.equal(root.get("isDeleted"), false));

            if (StringUtils.hasText(search)) {
                String likePattern = "%" + search.toLowerCase() + "%";
                Predicate titlePredicate = cb.like(cb.lower(root.get("title")), likePattern);
                predicates.add(cb.or(titlePredicate));
            }
            query.distinct(true);
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        Sort sort = Sort.by(Sort.Direction.ASC, "position");
        List<TaskEntity> tasks = taskRepository.findAll(spec, sort);

        return convertTasksToDtoList(tasks);
    }

    private List<TaskDTO.TaskListByProjectDTO> convertTasksToDtoList(List<TaskEntity> tasks) {
        if (tasks.isEmpty()) {
            return Collections.emptyList();
        }

        List<Integer> taskIds = tasks.stream().map(TaskEntity::getId).collect(Collectors.toList());
        List<UserTaskEntity> userTasks = userTaskRepository.findByTasks_IdIn(taskIds);

        Map<Integer, List<UserTaskEntity>> userTasksByTaskId = userTasks.stream()
                .collect(Collectors.groupingBy(ut -> ut.getTasks().getId()));

        return tasks.stream().map(task -> {
            List<TaskDTO.UserRelatedDTO> relatedUsers = userTasksByTaskId
                    .getOrDefault(task.getId(), Collections.emptyList())
                    .stream()
                    .map(ut -> {
                        UserEntity user = ut.getUsers();
                        UserInfoEntity userInfo = user.getUserInfo();
                        String fullName = ((userInfo.getFirstName() != null ? userInfo.getFirstName() : "") + " " + (userInfo.getLastName() != null ? userInfo.getLastName() : "")).trim();
                        String nameToUse = !fullName.isBlank() ? fullName : user.getUsername();

                        return TaskDTO.UserRelatedDTO.builder()
                                .username(user.getUsername())
                                .fullName(nameToUse)
                                .role(ut.getRole())
                                .roleName(getRoleName(ut.getRole()))
                                .build();
                    })
                    .collect(Collectors.toList());

            return TaskDTO.TaskListByProjectDTO.builder()
                    .id(task.getId())
                    .heading(task.getHeading())
                    .title(task.getTitle())
                    .status(TaskEnum.Status.getDescriptionByCode(task.getStatus()))
                    .note(task.getNote())
                    .deadline(task.getDeadline())
                    .position(task.getPosition())
                    .requestStatus(TaskEnum.RequestStatus.getDescriptionByCode(task.getRequestStatus()))
                    .createdAt(task.getCreatedAt())
                    .createdBy(task.getCreatedBy())
                    .updatedAt(task.getUpdatedAt())
                    .updatedBy(task.getUpdatedBy())
                    .version(task.getVersion())
                    .projectName(task.getProjects().getName())
                    .relatedUsers(relatedUsers)
                    .build();
        }).collect(Collectors.toList());
    }

    public PaginatedResponse<TaskDTO.TaskListByUserDTO> listTasksByUser(TaskDTO.TaskListByUserSearchRequest request) {
        Sort sort = Sort.by(request.getSortBy() == null || request.getSortBy().isBlank() ? "t.heading" : request.getSortBy());
        sort = "desc".equalsIgnoreCase(request.getSortDirection()) ? sort.descending() : sort.ascending();
        Pageable pageable = PageRequest.of(request.getPage(), request.getSize(), sort);

        Page<Object[]> pageData = userTaskRepository.findTasksByUserId(
                request.getUserId(),
                request.getKeyword(),
                request.getStatus(),
                request.getRequestStatus(),
                pageable
        );

        Map<Integer, TaskDTO.TaskListByUserDTO> dtoMap = new LinkedHashMap<>();

        for (Object[] row : pageData.getContent()) {
            TaskEntity task = (TaskEntity) row[0];
            String projectName = (String) row[1];
            Integer role = (Integer) row[2];
            String username = (String) row[3];
            String firstName = (String) row[4];
            String lastName = (String) row[5];

            String fullName = ((firstName != null ? firstName : "") + " " + (lastName != null ? lastName : "")).trim();
            String nameToUse = !fullName.isBlank() ? fullName : username;

            TaskDTO.TaskListByUserDTO dto = dtoMap.computeIfAbsent(task.getId(), id -> TaskDTO.TaskListByUserDTO.builder()
                    .id(task.getId())
                    .title(task.getTitle())
                    .status(TaskEnum.Status.getDescriptionByCode(task.getStatus()))
                    .note(task.getNote())
                    .heading(task.getHeading())
                    .deadline(task.getDeadline())
                    .requestStatus(TaskEnum.RequestStatus.getDescriptionByCode(task.getRequestStatus()))
                    .createdAt(task.getCreatedAt() != null ? task.getCreatedAt().atZone(ZoneId.systemDefault()).toLocalDateTime() : null)
                    .createdBy(task.getCreatedBy())
                    .updatedAt(task.getUpdatedAt() != null ? task.getUpdatedAt().atZone(ZoneId.systemDefault()).toLocalDateTime() : null)
                    .updatedBy(task.getUpdatedBy())
                    .version(task.getVersion())
                    .projectName(projectName)
                    .relatedUsers(new ArrayList<>())
                    .build());

            dto.getRelatedUsers().add(TaskDTO.UserRelatedDTO.builder()
                    .username(username)
                    .fullName(nameToUse)
                    .role(role)
                    .roleName(getRoleName(role))
                    .build());
        }

        return PaginatedResponse.<TaskDTO.TaskListByUserDTO>builder()
                .data(new ArrayList<>(dtoMap.values()))
                .currentPage(pageData.getNumber())
                .pageSize(pageData.getSize())
                .totalItems(pageData.getTotalElements())
                .totalPages(pageData.getTotalPages())
                .build();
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
        UserEntity approver = null;
        if (request.approverId() != null) {
            approver = userRepository.findById(request.approverId())
                    .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Không tìm thấy ApproverId: " + request.approverId()));
        }
        UserEntity assignee = null;
        if(request.assigneeId() != null) {
            assignee = userRepository.findById(request.assigneeId())
                    .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Không tìm thấy AssigneeId: " + request.assigneeId()));
        }
        TaskEntity task = TaskEntity.builder()
                .parent(parent)
                .projects(project)
                .heading(request.heading())
                .title(request.title())
                .content(request.content())
                .status(TaskEnum.Status.IN_PROGRESS.getCode())
                .note(request.note())
                .deadline(request.deadline())
                .requestStatus(TaskEnum.RequestStatus.PENDING.getCode())
                .createdAt(LocalDateTime.now())
                .createdBy(CommonUtils.getCurrentUserName())
                .isDeleted(false)
                .version(1)
                .description(request.description())
                .build();

        // Save TaskEntity
        task = taskRepository.save(task);
        // Thêm các UserTask liên quan
        addUserTaskIfPresent(request.assignerId(), task, UserTaskEnum.ASSIGNER);
        addUserTaskIfPresent(request.assigneeId(), task, UserTaskEnum.ASSIGNEE);
        addUserTaskIfPresent(request.approverId(), task, UserTaskEnum.APPROVER);
        addUserTasks(request.observerIds(), task, UserTaskEnum.OBSERVER);
        return mapToTaskListDTO(task, approver, assignee);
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

        userTaskRepository.deleteAll(userTaskRepository.findByTasks_Id(task.getId()));

        addUserTaskIfPresent(request.assignerId(), task, UserTaskEnum.ASSIGNER);
        addUserTaskIfPresent(request.assigneeId(), task, UserTaskEnum.ASSIGNEE);
        addUserTaskIfPresent(request.approverId(), task, UserTaskEnum.APPROVER);
        addUserTasks(request.observerIds(), task, UserTaskEnum.OBSERVER);
        addUserTasks(request.observerIds(), task, UserTaskEnum.OBSERVER);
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
    private List<TaskDTO.TaskListByProjectDTO> mapTaskResultsToDtoList(List<Object[]> results) {
        Map<Integer, TaskDTO.TaskListByProjectDTO> dtoMap = new LinkedHashMap<>();

        for (Object[] row : results) {
            TaskEntity task = (TaskEntity) row[0];
            String username = (String) row[1];
            String firstName = (String) row[2];
            String lastName = (String) row[3];
            Integer roleCode = (Integer) row[4];

            // Compute ifAbsent ensures we only create the main DTO once per task ID
            TaskDTO.TaskListByProjectDTO dto = dtoMap.computeIfAbsent(task.getId(), id ->
                    TaskDTO.TaskListByProjectDTO.builder()
                            .id(task.getId())
                            .heading(task.getHeading())
                            .title(task.getTitle())
                            .status(TaskEnum.Status.getDescriptionByCode(task.getStatus()))
                            .note(task.getNote())
                            .deadline(task.getDeadline())
                            .position(task.getPosition())
                            .requestStatus(TaskEnum.RequestStatus.getDescriptionByCode(task.getRequestStatus()))
                            .createdAt(task.getCreatedAt())
                            .createdBy(task.getCreatedBy())
                            .updatedAt(task.getUpdatedAt())
                            .updatedBy(task.getUpdatedBy())
                            .version(task.getVersion())
                            .projectName(task.getProjects().getName())
                            .relatedUsers(new ArrayList<>())
                            .build()
            );

            // If user details are present for this row, create and add the UserRelatedDTO
            if (username != null && roleCode != null) {
                String fullName = ((firstName != null ? firstName : "") + " " + (lastName != null ? lastName : "")).trim();
                String nameToUse = !fullName.isBlank() ? fullName : username;

                dto.getRelatedUsers().add(TaskDTO.UserRelatedDTO.builder()
                        .username(username)
                        .fullName(nameToUse)
                        .role(roleCode)
                        .roleName(getRoleName(roleCode)) // Map code to name
                        .build());
            }
        }
        return new ArrayList<>(dtoMap.values());
    }

    private TaskDTO.TaskListDTO mapToTaskListDTO(TaskEntity task, UserEntity approver, UserEntity assignee) {
        return TaskDTO.TaskListDTO.builder()
                .id(task.getId())
                .title(task.getTitle())
                .status(TaskEnum.Status.getDescriptionByCode(task.getStatus()))
                .note(task.getNote())
                .deadline(task.getDeadline())
                .requestStatus(TaskEnum.RequestStatus.getDescriptionByCode(task.getRequestStatus()))
                .createdAt(task.getCreatedAt())
                .createdBy(task.getCreatedBy())
                .updatedAt(task.getUpdatedAt())
                .updatedBy(task.getUpdatedBy())
                .version(task.getVersion())
                .approver(getUserDisplayName(approver))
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

    private void addUserTaskIfPresent(Integer userId, TaskEntity task, UserTaskEnum userTaskEnum) {
        if (userId != null) {
            UserEntity user = userRepository.findById(userId)
                    .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Không tìm thấy UserId: " + userId));
            userTaskRepository.save(new UserTaskEntity(null, user, task, userTaskEnum.getCode()));
        }
    }

    private void addUserTasks(List<Integer> userIds, TaskEntity task, UserTaskEnum userTaskEnum) {
        if (userIds != null && !userIds.isEmpty()) {
            for (Integer userId : userIds) {
                addUserTaskIfPresent(userId, task, userTaskEnum);
            }
        }
    }

    private String getRoleName(Integer role) {
        if (role == null) return null;
        return Arrays.stream(UserTaskEnum.values())
                .filter(e -> e.getCode().equals(role))
                .map(Enum::name)
                .findFirst()
                .orElse(null);
    }


}