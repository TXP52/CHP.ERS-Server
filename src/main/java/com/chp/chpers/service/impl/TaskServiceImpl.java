package com.chp.chpers.service.impl;

import com.chp.chpers.common.constant.*;
import com.chp.chpers.common.event.approval.ApprovalCancelledEvent;
import com.chp.chpers.common.event.approval.ApprovalExecutedEvent;
import com.chp.chpers.common.event.approval.ApprovalRejectedEvent;
import com.chp.chpers.common.event.notification.ApprovalRequestCreatedEvent;
import com.chp.chpers.common.event.task.*;
import com.chp.chpers.common.exception.APIException;
import com.chp.chpers.common.exception.ApprovalPendingException;
import com.chp.chpers.common.util.CommonUtil;
import com.chp.chpers.dto.AuditDTO;
import com.chp.chpers.dto.TaskDTO;
import com.chp.chpers.entity.*;
import com.chp.chpers.model.PaginatedResponse;
import com.chp.chpers.repository.*;
import com.chp.chpers.repository.specification.TaskSpecifications;
import com.chp.chpers.service.TaskService;
import com.chp.chpers.util.CommonUtils;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

@Slf4j
@Service
@RequiredArgsConstructor
public class TaskServiceImpl implements TaskService {
    private final TaskRepository taskRepository;
    private final UserTaskRepository userTaskRepository;
    private final ProjectRepository projectRepository;
    private final UserRepository userRepository;
    private final ApprovalRequestRepository approvalRequestRepository;
    private final ApplicationEventPublisher applicationEventPublisher;
    private final ProjectPermissionRepository projectPermissionRepository;


    // Lấy danh sách công việc theo project
    @Override
    public List<TaskDTO.TaskListByProjectDTO> getParentTasksByProject(Integer projectId, String search) {
        Specification<TaskEntity> spec = (root, query, cb) -> {
            root.fetch("projects", JoinType.LEFT);
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.isNull(root.get("parent")));
            predicates.add(cb.isFalse(root.get("isDeleted")));

            predicates.add(cb.equal(root.get("projects").get("id"), projectId));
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
            root.fetch("projects", JoinType.LEFT);
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("parent").get("id"), parentId));
            predicates.add(cb.isFalse(root.get("isDeleted")));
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

    // Lấy chi tiết công việc bao gồm thông tin người liên quan
    @Override
    @Transactional
    public TaskDTO.TaskDetailDTO getTaskDetail(Integer taskId) {
        TaskEntity task = taskRepository.findById(taskId)
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Không tìm thấy công việc với ID: " + taskId));

        List<UserTaskEntity> userTasks = userTaskRepository.findByTasks_Id(taskId);

        List<TaskDTO.UserRelatedDTO> relatedUsers = userTasks.stream().map(ut -> {
            UserEntity user = ut.getUsers();
            UserInfoEntity info = user.getUserInfo();
            String fullName = (info != null && info.getFirstName() != null && info.getLastName() != null)
                    ? info.getFirstName() + " " + info.getLastName()
                    : user.getUsername();

            return new TaskDTO.UserRelatedDTO(
                    user.getId(),
                    user.getUsername(),
                    fullName,
                    ut.getRole(),
                    getRoleName(ut.getRole()),
                    user.getAvatarUrl()
            );
        }).collect(Collectors.toList());

        long totalSubTasks = taskRepository.countByParentIdAndIsDeletedFalse(taskId);
        long completedSubTasks = 0;
        if (totalSubTasks > 0) {
            completedSubTasks = taskRepository.countByParentIdAndIsDeletedFalseAndStatus(taskId, TaskEnum.Status.COMPLETED.getCode());
        }

        // Bổ sung logic lấy breadcrumbs
        List<TaskDTO.TaskBreadcrumbItem> breadcrumbs = getTaskBreadcrumbs(task);

        // Tạo chuỗi taskKey theo định dạng "projectCode-taskKey"
        String taskKeyString = task.getProjects().getCode() + "-" + task.getTaskKey();

        return TaskDTO.TaskDetailDTO.builder()
                .id(task.getId())
                .parentId(task.getParent() != null ? task.getParent().getId() : null)
                .projectId(task.getProjects() != null ? task.getProjects().getId() : null)
                .heading(task.getHeading())
                .totalSubTasks((int) totalSubTasks)
                .completedSubTasks((int) completedSubTasks)
                .title(task.getTitle())
                .content(task.getContent())
                .status(TaskEnum.Status.getDescriptionByCode(task.getStatus()))
                .note(task.getNote())
                .startDate(task.getStartDate())
                .deadline(task.getDeadline())
                .requestStatus(TaskEnum.RequestStatus.getDescriptionByCode(task.getRequestStatus()))
                .description(task.getDescription())
                .isDeleted(task.getIsDeleted())
                .position(task.getPosition())
                .createdAt(task.getCreatedAt())
                .createdBy(task.getCreatedBy())
                .updatedAt(task.getUpdatedAt())
                .updatedBy(task.getUpdatedBy())
                .version(task.getVersion())
                .relatedUsers(relatedUsers)
                .breadcrumbs(breadcrumbs)
                .key(taskKeyString)
                .build();
    }

    @Override
    @Transactional
    public PaginatedResponse<TaskDTO.TaskListByUserDTO> listTasks(TaskDTO.TaskListByUserSearchRequest request, Integer userId) {
        Specification<TaskEntity> spec = (root, query, cb) -> {
            query.distinct(true);
            Join<TaskEntity, UserTaskEntity> userTaskJoin = root.join("userTasks", JoinType.INNER);
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(userTaskJoin.get("users").get("id"), userId));
            predicates.add(cb.isFalse(root.get("isDeleted")));
            predicates.add(cb.isFalse(root.get("projects").get("isDeleted")));
            if (request.getTaskRole() != null) {
                predicates.add(cb.equal(userTaskJoin.get("role"), request.getTaskRole()));
            }
            if (StringUtils.hasText(request.getKeyword())) {
                String likePattern = "%" + request.getKeyword().toLowerCase() + "%";
                Join<TaskEntity, ProjectEntity> projectJoin = root.join("projects", JoinType.INNER);
                Predicate titlePredicate = cb.like(cb.lower(root.get("title")), likePattern);
                Predicate projectPredicate = cb.like(cb.lower(projectJoin.get("name")), likePattern);
                predicates.add(cb.or(titlePredicate, projectPredicate));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        Pageable pageable = PageRequest.of(
                request.getPage(),
                request.getSize(),
                Sort.by(Sort.Direction.fromString(request.getSortDirection()), request.getSortBy())
        );
        Page<TaskEntity> pageData = taskRepository.findAll(spec, pageable);
        List<TaskEntity> tasksOnPage = pageData.getContent();

        if (tasksOnPage.isEmpty()) {
            return new PaginatedResponse<>(Collections.emptyList(), request.getPage(), request.getSize(), 0, 0);
        }

        List<Integer> taskIds = tasksOnPage.stream().map(TaskEntity::getId).collect(Collectors.toList());
        Map<Integer, List<UserTaskEntity>> userTasksByTaskId = userTaskRepository
                .findByTasks_IdIn(taskIds).stream()
                .collect(Collectors.groupingBy(ut -> ut.getTasks().getId()));

        List<TaskDTO.TaskListByUserDTO> dtoList = tasksOnPage.stream().map(task -> {
            List<UserTaskEntity> relatedUserTasks = userTasksByTaskId.getOrDefault(task.getId(), Collections.emptyList());

            List<TaskDTO.UserRelatedDTO> relatedUsersDtoList = relatedUserTasks.stream()
                    .map(ut -> new TaskDTO.UserRelatedDTO(
                            ut.getUsers().getId(),
                            ut.getUsers().getUsername(),
                            CommonUtil.generateFullName(ut.getUsers().getUserInfo()),
                            ut.getRole(),
                            getRoleName(ut.getRole()),
                            ut.getUsers().getAvatarUrl()
                    ))
                    .collect(Collectors.toList());

            return TaskDTO.TaskListByUserDTO.builder()
                    .id(task.getId())
                    .key(task.getProjects().getCode() + "-" + task.getTaskKey())
                    .title(task.getTitle())
                    .heading(task.getHeading())
                    .createdBy(task.getCreatedBy())
                    .createdAt(task.getCreatedAt())
                    .projectName(task.getProjects().getName())
                    .projectId(task.getProjects().getId()) // Thêm projectId
                    .status(TaskEnum.Status.getDescriptionByCode(task.getStatus()))
                    .deadline(task.getDeadline())
                    .requestStatus(TaskEnum.RequestStatus.getDescriptionByCode(task.getRequestStatus()))
                    .relatedUsers(relatedUsersDtoList) // Gán danh sách
                    .build();
        }).collect(Collectors.toList());

        return new PaginatedResponse<>(
                dtoList,
                pageData.getNumber(),
                pageData.getSize(),
                pageData.getTotalElements(),
                pageData.getTotalPages()
        );
    }

    @Override
    @Transactional
    public PaginatedResponse<TaskDTO.TaskListByUserDTO> listTasksByUser(TaskDTO.TaskListByUserSearchRequest request) {
        Integer currentUserId = CommonUtils.getCurrentUserId();
        if (currentUserId == null) {
            throw new APIException(ErrorEnum.UNAUTHORIZED, "Không thể xác thực người dùng.");
        }

        Specification<TaskEntity> spec = (root, query, cb) -> {
            query.distinct(true);
            Join<TaskEntity, UserTaskEntity> userTaskJoin = root.join("userTasks", JoinType.INNER);
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(userTaskJoin.get("users").get("id"), currentUserId));
            predicates.add(cb.isFalse(root.get("isDeleted")));
            if (request.getTaskRole() != null) {
                predicates.add(cb.equal(userTaskJoin.get("role"), request.getTaskRole()));
            }
            if (StringUtils.hasText(request.getKeyword())) {
                String likePattern = "%" + request.getKeyword().toLowerCase() + "%";
                Join<TaskEntity, ProjectEntity> projectJoin = root.join("projects", JoinType.INNER);
                Predicate titlePredicate = cb.like(cb.lower(root.get("title")), likePattern);
                Predicate projectPredicate = cb.like(cb.lower(projectJoin.get("name")), likePattern);
                predicates.add(cb.or(titlePredicate, projectPredicate));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        Pageable pageable = PageRequest.of(
                request.getPage(),
                request.getSize(),
                Sort.by(Sort.Direction.fromString(request.getSortDirection()), request.getSortBy())
        );
        Page<TaskEntity> pageData = taskRepository.findAll(spec, pageable);
        List<TaskEntity> tasksOnPage = pageData.getContent();

        if (tasksOnPage.isEmpty()) {
            return new PaginatedResponse<>(Collections.emptyList(), request.getPage(), request.getSize(), 0, 0);
        }

        List<Integer> taskIds = tasksOnPage.stream().map(TaskEntity::getId).collect(Collectors.toList());
        Map<Integer, List<UserTaskEntity>> userTasksByTaskId = userTaskRepository
                .findByTasks_IdIn(taskIds).stream()
                .collect(Collectors.groupingBy(ut -> ut.getTasks().getId()));

        List<TaskDTO.TaskListByUserDTO> dtoList = tasksOnPage.stream().map(task -> {
            List<UserTaskEntity> relatedUserTasks = userTasksByTaskId.getOrDefault(task.getId(), Collections.emptyList());

            List<TaskDTO.UserRelatedDTO> relatedUsersDtoList = relatedUserTasks.stream()
                    .map(ut -> new TaskDTO.UserRelatedDTO(
                            ut.getUsers().getId(),
                            ut.getUsers().getUsername(),
                            CommonUtil.generateFullName(ut.getUsers().getUserInfo()),
                            ut.getRole(),
                            getRoleName(ut.getRole()),
                            ut.getUsers().getAvatarUrl()
                    ))
                    .collect(Collectors.toList());

            return TaskDTO.TaskListByUserDTO.builder()
                    .id(task.getId())
                    .key(task.getProjects().getCode() + "-" + task.getTaskKey())
                    .title(task.getTitle())
                    .heading(task.getHeading())
                    .createdBy(task.getCreatedBy())
                    .createdAt(task.getCreatedAt())
                    .projectName(task.getProjects().getName())
                    .projectId(task.getProjects().getId()) // Thêm projectId
                    .status(TaskEnum.Status.getDescriptionByCode(task.getStatus()))
                    .deadline(task.getDeadline())
                    .requestStatus(TaskEnum.RequestStatus.getDescriptionByCode(task.getRequestStatus()))
                    .relatedUsers(relatedUsersDtoList) // Gán danh sách
                    .build();
        }).collect(Collectors.toList());

        return new PaginatedResponse<>(
                dtoList,
                pageData.getNumber(),
                pageData.getSize(),
                pageData.getTotalElements(),
                pageData.getTotalPages()
        );
    }


    @Transactional
    @Override
    public TaskDTO.TaskDetailDTO createTask(TaskDTO.CreateTaskRequest request) {
        if (!request.isDeadlineValid()) {
            throw new APIException(ErrorEnum.TASK_DEADLINE_IN_THE_PAST, "Ngày kết thúc của công việc phải là ngày trong tương lai và sau ngày bắt đầu.");
        }
        ProjectEntity project = projectRepository.findById(request.projectId())
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Không tìm thấy dự ám: " + request.projectId()));

        TaskEntity parent = null;
        if (request.parentId() != null) {
            parent = taskRepository.findById(request.parentId())
                    .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Không tìm thấy Parent TaskId: " + request.parentId()));
        }

        Set<Integer> allUserIds = new HashSet<>();
        if (request.assignerId() != null) allUserIds.addAll(request.assignerId());
        if (request.assigneeId() != null) allUserIds.addAll(request.assigneeId());
        if (request.approverId() != null) allUserIds.addAll(request.approverId());
        if (request.observerIds() != null) allUserIds.addAll(request.observerIds());
        Map<Integer, UserEntity> userMap = userRepository.findAllById(allUserIds).stream()
                .collect(Collectors.toMap(UserEntity::getId, user -> user));

        // Tính toán heading cho task mới
        int newHeading = (parent != null) ? parent.getHeading() + 1 : 1;
        Optional<TaskEntity> lastTask = (parent != null)
                ? taskRepository.findTopByParentIdAndIsDeletedFalseOrderByPositionDesc(request.parentId())
                : taskRepository.findTopByProjectsIdAndParentIsNullAndIsDeletedFalseOrderByPositionDesc(request.projectId());
        // Tính toán vị trí mới cho task
        double newPosition = lastTask.map(task -> task.getPosition() + 1.0).orElse(1.0);
        // Tính toán taskKey mới
        Integer lastTaskKey = taskRepository.findTopByProjectsIdOrderByTaskKeyDesc(request.projectId()).map(TaskEntity::getTaskKey).orElse(0);
        int newTaskKey = lastTaskKey + 1;

        TaskEntity task = TaskEntity.builder()
                .startDate(request.startDate())
                .parent(parent)
                .projects(project)
                .heading(newHeading)
                .title(request.title())
                .content(request.content())
                .status(TaskEnum.Status.ASSIGNED.getCode())
                .note(request.note())
                .deadline(request.deadline())
                .requestStatus(null)
                .createdAt(LocalDateTime.now())
                .createdBy(CommonUtils.getCurrentUserName())
                .isDeleted(false)
                .version(1)
                .description(request.description())
                .position(newPosition)
                .taskKey(newTaskKey)
                .history(CommonUtils.MAPPER.createArrayNode())
                .userTasks(new HashSet<>())
                .build();

        // Thêm các UserTask liên quan
        addUserTasks(request.assignerId(), task, UserTaskEnum.ASSIGNER, userMap);
        addUserTasks(request.assigneeId(), task, UserTaskEnum.ASSIGNEE, userMap);
        addUserTasks(request.approverId(), task, UserTaskEnum.APPROVER, userMap);
        addUserTasks(request.observerIds(), task, UserTaskEnum.OBSERVER, userMap);

        ObjectNode initialHistoryEntry = createHistoryEntry(task, "Tạo mới công việc", null, 1);
        ArrayNode history = CommonUtils.MAPPER.createArrayNode();
        history.add(initialHistoryEntry);
        task.setHistory(history);

        TaskEntity savedTask = taskRepository.save(task);

        applicationEventPublisher.publishEvent(new TaskCreatedEvent(
                this,
                savedTask.getId(),
                savedTask.getTitle(),
                savedTask.getProjects().getId(),
                (request.assigneeId() != null && !request.assigneeId().isEmpty()) ? request.assigneeId().get(0) : null,
                CommonUtils.getCurrentUserName()
        ));

        return getTaskDetail(savedTask.getId());
    }

    @Transactional
    @Override
    public void updateTask(Integer id, TaskDTO.UpdateTaskRequest request) {
        // 1. Kiểm tra tính hợp lệ của deadline
        if (!request.isDeadlineValid()) {
            throw new APIException(ErrorEnum.TASK_DEADLINE_BEFORE_START_DATE, "Deadline của công việc phải bằng hoặc sau ngày bắt đầu.");
        }

        // 2. Lấy thông tin công việc và các user liên quan
        TaskEntity task = taskRepository.findByIdWithDetails(id)
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Không tìm thấy công việc: " + id));

        // 3. Tạo snapshot trạng thái CŨ để so sánh và ghi lịch sử
        ObjectNode beforeSnapshot = buildTaskSnapshot(task, task.getUserTasks());
        int currentVersion = task.getVersion() != null ? task.getVersion() : 1;

        // 4. Cập nhật các trường thông tin cơ bản của công việc
        if (request.title() != null) task.setTitle(request.title());
        if (request.content() != null) task.setContent(request.content());
        if (request.note() != null) task.setNote(request.note());
        if (request.deadline() != null) task.setDeadline(request.deadline());
        if (request.startDate() != null) task.setStartDate(request.startDate());
        if (request.description() != null) task.setDescription(request.description());

        // 5. [TỐI ƯU] Xử lý cập nhật danh sách người dùng một cách hiệu quả
        updateUserAssignments(task, request);

        // 6. Chụp snapshot trạng thái MỚI sau khi đã thay đổi
        ObjectNode afterSnapshot = buildTaskSnapshot(task, task.getUserTasks());

        // 7. Tạo "delta" (sự khác biệt) để ghi vào lịch sử
        // (Cần userMap để hiển thị tên người dùng trong lịch sử)
        Set<Integer> allUserIds = gatherAllUserIds(task, request);
        Map<Integer, UserEntity> userMap = userRepository.findAllById(allUserIds).stream()
                .collect(Collectors.toMap(UserEntity::getId, user -> user));
        ArrayNode delta = generateDelta(beforeSnapshot, afterSnapshot, userMap);

        // 8. Nếu có thay đổi, mới thực hiện ghi vào CSDL và phát sự kiện
        if (!delta.isEmpty()) {
            task.setUpdatedAt(LocalDateTime.now());
            task.setUpdatedBy(CommonUtils.getCurrentUserName());

            // Tạo bản ghi lịch sử
            ObjectNode historyEntry = createHistoryEntry(task, "Cập nhật công việc", delta, currentVersion + 1);
            ArrayNode history = (task.getHistory() != null && task.getHistory().isArray())
                    ? (ArrayNode) task.getHistory() : CommonUtils.MAPPER.createArrayNode();
            history.add(historyEntry);
            task.setHistory(history);

            // Phát sự kiện thông báo về các trường đã được cập nhật
            List<String> updatedFields = StreamSupport.stream(delta.spliterator(), false)
                    .map(jsonNode -> jsonNode.get("field").asText())
                    .collect(Collectors.toList());
            applicationEventPublisher.publishEvent(new TaskInfoUpdatedEvent(
                    this,
                    task.getId(),
                    updatedFields,
                    CommonUtils.getCurrentUserName(),
                    task.getProjects().getId()
            ));

            taskRepository.save(task);
        } else {
            log.info("Không có thay đổi nào được phát hiện cho Task ID: {}. Không tạo bản ghi lịch sử.", id);
        }
    }

    /**
     * [HÀM HỖ TRỢ MỚI] Cập nhật danh sách người dùng được phân công một cách tối ưu.
     */
    private void updateUserAssignments(TaskEntity task, TaskDTO.UpdateTaskRequest request) {
        // Cập nhật cho từng vai trò: Assigner, Assignee, Approver, Observer
        updateRoleAssignments(task, request.assignerIds(), UserTaskEnum.ASSIGNER);
        updateRoleAssignments(task, request.assigneeIds(), UserTaskEnum.ASSIGNEE);
        updateRoleAssignments(task, request.approverIds(), UserTaskEnum.APPROVER);
        updateRoleAssignments(task, request.observerIds(), UserTaskEnum.OBSERVER);
    }

    /**
     * [HÀM HỖ TRỢ MỚI] So sánh và cập nhật danh sách user cho một vai trò cụ thể.
     */
    private void updateRoleAssignments(TaskEntity task, List<Integer> newUserIds, UserTaskEnum role) {
        if (newUserIds == null) {
            return; // Nếu request không có danh sách cho vai trò này, bỏ qua
        }

        Set<Integer> newIdSet = new HashSet<>(newUserIds);

        // Lấy danh sách user hiện tại của vai trò này từ trong task
        Set<UserTaskEntity> currentAssignments = task.getUserTasks().stream()
                .filter(ut -> ut.getRole().equals(role.getCode()))
                .collect(Collectors.toSet());

        Set<Integer> currentIdSet = currentAssignments.stream()
                .map(ut -> ut.getUsers().getId())
                .collect(Collectors.toSet());

        // Tìm những user cần xóa: có trong danh sách cũ nhưng không có trong danh sách mới
        List<UserTaskEntity> toRemove = currentAssignments.stream()
                .filter(ut -> !newIdSet.contains(ut.getUsers().getId()))
                .toList();

        // Tìm những ID user cần thêm: có trong danh sách mới nhưng không có trong danh sách cũ
        Set<Integer> toAddIds = newIdSet.stream()
                .filter(id -> !currentIdSet.contains(id))
                .collect(Collectors.toSet());

        // Thực hiện xóa
        if (!toRemove.isEmpty()) {
            task.getUserTasks().removeAll(toRemove);
        }

        // Thực hiện thêm mới
        if (!toAddIds.isEmpty()) {
            List<UserEntity> usersToAdd = userRepository.findAllById(toAddIds);
            for (UserEntity user : usersToAdd) {
                task.getUserTasks().add(new UserTaskEntity(null, user, task, role.getCode()));
            }
        }
    }

    /**
     * [HÀM HỖ TRỢ MỚI] Gom tất cả các ID người dùng từ trạng thái cũ và mới để truy vấn một lần.
     */
    private Set<Integer> gatherAllUserIds(TaskEntity task, TaskDTO.UpdateTaskRequest request) {
        Set<Integer> allUserIds = new HashSet<>();
        task.getUserTasks().forEach(ut -> allUserIds.add(ut.getUsers().getId()));
        if (request.assignerIds() != null) allUserIds.addAll(request.assignerIds());
        if (request.assigneeIds() != null) allUserIds.addAll(request.assigneeIds());
        if (request.approverIds() != null) allUserIds.addAll(request.approverIds());
        if (request.observerIds() != null) allUserIds.addAll(request.observerIds());
        return allUserIds;
    }

    @Override
    @Transactional
    public void deleteTask(Integer id) {
        TaskEntity taskDelete = taskRepository.findByIdWithDetails(id)
                .orElseThrow(() -> new APIException(
                        ErrorEnum.RESOURCE_NOT_FOUND,
                        "Không tìm thấy kỹ năng ID " + id
                ));

        if (Boolean.TRUE.equals(taskDelete.getIsDeleted())) {
            throw new APIException(ErrorEnum.TASK_ALREADY_DELETED, "Công việc này đã được xóa trước đó.");
        }

        // Thu thập ID của tất cả các công việc sẽ bị xóa
        List<TaskEntity> tasksToModify = new ArrayList<>();
        collectTasksToDeleteRecursively(taskDelete, tasksToModify);
        List<Integer> taskIds = tasksToModify.stream().map(TaskEntity::getId).toList();

        // Tải đầy đủ thông tin của tất cả các task này trong một lần để ghi log
        List<TaskEntity> detailedTasks = taskRepository.findAllByIdWithDetails(taskIds);
        Map<Integer, TaskEntity> detailedTaskMap = detailedTasks.stream()
                .collect(Collectors.toMap(TaskEntity::getId, task -> task));

        LocalDateTime now = LocalDateTime.now();
        String currentUser = CommonUtils.getCurrentUserName();

        for (TaskEntity taskToDelete : tasksToModify) {
            TaskEntity detailedTask = detailedTaskMap.get(taskDelete.getId());
            if (detailedTask == null) continue;

            // Chụp snapshot CŨ
            ObjectNode beforeSnapshot = buildTaskSnapshot(detailedTask, detailedTask.getUserTasks());
            int currentVersion = detailedTask.getVersion() != null ? detailedTask.getVersion() : 1;

            detailedTask.setIsDeleted(true);
            detailedTask.setUpdatedAt(now);
            detailedTask.setUpdatedBy(currentUser);

            // Tạo snapshot MỚI và delta
            ObjectNode afterSnapshot = buildTaskSnapshot(detailedTask, detailedTask.getUserTasks());
            Map<Integer, UserEntity> userMap = detailedTask.getUserTasks().stream()
                    .map(UserTaskEntity::getUsers).distinct().collect(Collectors.toMap(UserEntity::getId, u -> u));
            ArrayNode delta = generateDelta(beforeSnapshot, afterSnapshot, userMap);

            // Xác định nội dung log
            String action = detailedTask.getId().equals(id)
                    ? "Xóa công việc (và các công việc con)"
                    : "Công việc bị xoá theo công việc cha";

            // Ghi lịch sử
            ObjectNode historyEntry = createHistoryEntry(detailedTask, action, delta, currentVersion + 1);
            ArrayNode history = (detailedTask.getHistory() != null && detailedTask.getHistory().isArray())
                    ? (ArrayNode) detailedTask.getHistory() : CommonUtils.MAPPER.createArrayNode();
            history.add(historyEntry);
            detailedTask.setHistory(history);
        }

        taskRepository.saveAll(detailedTaskMap.values());

        applicationEventPublisher.publishEvent(new TaskDeletedEvent(
                this,
                id,
                taskDelete.getTitle(),
                taskDelete.getProjects().getId(),
                CommonUtils.getCurrentUserName()
        ));

    }

    // Ghi log thay đổi phân công người dùng
    @Override
    @Transactional
    public void assignUserToTask(TaskDTO.AssignUserToTaskRequest request) {
        TaskEntity task = taskRepository.findByIdWithDetails(request.taskId())
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Không tìm thấy công việc: " + request.taskId()));

        Set<Integer> allUserIds = new HashSet<>(request.userIds());
        task.getUserTasks().forEach(ut -> allUserIds.add(ut.getUsers().getId()));
        // Tạo một bản đồ (map) để tra cứu User, tránh query DB nhiều lần
        Map<Integer, UserEntity> userMap = userRepository.findAllById(allUserIds).stream()
                .collect(Collectors.toMap(UserEntity::getId, user -> user));
        // Chụp snapshot trạng thái phân công CŨ
        ObjectNode beforeSnapshot = buildTaskSnapshot(task, task.getUserTasks());
        int currentVersion = task.getVersion() != null ? task.getVersion() : 1;

        // Lấy danh sách user đã được gán vai trò này để tránh thêm trùng lặp
        Set<Integer> existingUserIdsForRole = task.getUserTasks().stream()
                .filter(ut -> ut.getRole().equals(request.role()))
                .map(ut -> ut.getUsers().getId())
                .collect(Collectors.toSet());
        List<Integer> usersToActuallyAdd = request.userIds().stream()
                .filter(userId -> !userTaskRepository.existsByTasks_IdAndUsers_IdAndRole(request.taskId(), userId, request.role()))
                .toList();
        if (usersToActuallyAdd.isEmpty()) {
            log.info("Không có user mới nào để gán cho vai trò '{}' trong task {}", getRoleName(request.role()), request.taskId());
            return;
        }

        boolean wasChanged = false;
        for (Integer userIdToAdd : request.userIds()) {
            if (!existingUserIdsForRole.contains(userIdToAdd)) {
                UserEntity user = userMap.get(userIdToAdd);
                if (user != null) {
                    task.getUserTasks().add(new UserTaskEntity(null, user, task, request.role()));
                    wasChanged = true; // Đánh dấu là đã có sự thay đổi
                }
            }
        }

        if (wasChanged) {
            // Chụp snapshot SAU khi thay đổi
            ObjectNode afterSnapshot = buildTaskSnapshot(task, task.getUserTasks());

            // Tạo delta
            ArrayNode delta = generateDelta(beforeSnapshot, afterSnapshot, userMap);

            // Tạo và lưu bản ghi lịch sử
            String actionMessage = String.format("Gán vai trò '%s' cho người dùng", getRoleName(request.role()));
            ObjectNode historyEntry = createHistoryEntry(task, actionMessage, delta, currentVersion + 1);

            ArrayNode history = (task.getHistory() != null && task.getHistory().isArray())
                    ? (ArrayNode) task.getHistory()
                    : CommonUtils.MAPPER.createArrayNode();
            history.add(historyEntry);
            task.setHistory(history);

            task.setUpdatedAt(LocalDateTime.now());
            task.setUpdatedBy(CommonUtils.getCurrentUserName());

            taskRepository.save(task);

            String actorUsername = CommonUtils.getCurrentUserName();
            String roleName = getRoleName(request.role());
            usersToActuallyAdd.forEach(userId ->
                    applicationEventPublisher.publishEvent(new TaskAssignmentChangedEvent(
                            this,
                            request.taskId(),
                            userId,
                            roleName,
                            actorUsername,
                            TaskAssignmentChangedEvent.ChangeType.ASSIGNED,
                            task.getProjects().getId()
                    ))
            );
        }
    }

    // Ghi log xóa phân công người dùng
    @Transactional
    @Override
    public void removeUserFromTask(TaskDTO.AssignUserToTaskRequest request) {
        // 1. Lấy thông tin công việc, đảm bảo nó tồn tại
        TaskEntity task = taskRepository.findByIdWithDetails(request.taskId())
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Không tìm thấy công việc: " + request.taskId()));

        // 2. Lấy danh sách tất cả người dùng liên quan để có thể tạo delta log chính xác
        Set<Integer> allUserIdsInvolved = task.getUserTasks().stream()
                .map(ut -> ut.getUsers().getId())
                .collect(Collectors.toSet());
        Map<Integer, UserEntity> userMap = userRepository.findAllById(allUserIdsInvolved).stream()
                .collect(Collectors.toMap(UserEntity::getId, user -> user));

        // 3. Chụp snapshot trạng thái phân công CŨ để ghi lại lịch sử
        ObjectNode beforeSnapshot = buildTaskSnapshot(task, task.getUserTasks());
        int currentVersion = task.getVersion() != null ? task.getVersion() : 1;

        // 4. [TỐI ƯU] Xóa trực tiếp các bản ghi user-task khỏi CSDL
        long deletedCount = userTaskRepository.deleteByTasks_IdAndUsers_IdInAndRole(
                request.taskId(), request.userIds(), request.role()
        );

        // Nếu không có bản ghi nào bị xóa, có thể là do user không được gán vai trò đó
        if (deletedCount == 0) {
            log.warn("Không tìm thấy user nào với vai trò '{}' để loại bỏ khỏi task {}", getRoleName(request.role()), request.taskId());
            return; // Kết thúc sớm, không cần làm gì thêm
        }

        // 5. Đồng bộ lại trạng thái trong bộ nhớ của đối tượng 'task' để tạo snapshot 'after' chính xác
        task.getUserTasks().removeIf(ut ->
                ut.getRole().equals(request.role()) && request.userIds().contains(ut.getUsers().getId())
        );

        // 6. Chụp snapshot SAU khi thay đổi và tạo delta
        ObjectNode afterSnapshot = buildTaskSnapshot(task, task.getUserTasks());
        ArrayNode delta = generateDelta(beforeSnapshot, afterSnapshot, userMap);

        // 7. Tạo và lưu bản ghi lịch sử
        String actionMessage = String.format("Gỡ vai trò '%s' khỏi người dùng", getRoleName(request.role()));
        ObjectNode historyEntry = createHistoryEntry(task, actionMessage, delta, currentVersion + 1);

        ArrayNode history = (task.getHistory() != null && task.getHistory().isArray())
                ? (ArrayNode) task.getHistory()
                : CommonUtils.MAPPER.createArrayNode();
        history.add(historyEntry);
        task.setHistory(history);

        task.setUpdatedAt(LocalDateTime.now());
        task.setUpdatedBy(CommonUtils.getCurrentUserName());

        taskRepository.save(task);

        // 8. Phát sự kiện cho mỗi người dùng đã bị gỡ bỏ
        String actorUsername = CommonUtils.getCurrentUserName();
        String roleName = getRoleName(request.role());
        request.userIds().forEach(userId ->
                applicationEventPublisher.publishEvent(new TaskAssignmentChangedEvent(
                        this,
                        request.taskId(),
                        userId,
                        roleName,
                        actorUsername,
                        TaskAssignmentChangedEvent.ChangeType.REMOVED,
                        task.getProjects().getId()
                ))
        );
    }

    // Phục hồi task đã xóa
    @Transactional
    @Override
    public void restoreTask(Integer id) {
        TaskEntity taskToRestore = taskRepository.findByIdWithDetails(id)
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Không tìm thấy task ID " + id));

        if (!Boolean.TRUE.equals(taskToRestore.getIsDeleted())) {
            throw new APIException(ErrorEnum.TASK_NOT_BEEN_DELETED, "Công việc này không ở trạng thái đã xóa.");
        }

        // Thu thập ID của tất cả các công việc sẽ được khôi phục
        List<TaskEntity> tasksToModify = new ArrayList<>();
        collectTasksToRestoreRecursively(taskToRestore, tasksToModify);
        List<Integer> taskIds = tasksToModify.stream().map(TaskEntity::getId).toList();

        // Tải đầy đủ thông tin của tất cả các task này
        List<TaskEntity> detailedTasks = taskRepository.findAllByIdWithDetails(taskIds);
        Map<Integer, TaskEntity> detailedTaskMap = detailedTasks.stream()
                .collect(Collectors.toMap(TaskEntity::getId, task -> task));

        LocalDateTime now = LocalDateTime.now();
        String currentUser = CommonUtils.getCurrentUserName();

        // Đánh dấu tất cả là chưa xóa
        for (TaskEntity task : tasksToModify) {
            TaskEntity detailedTask = detailedTaskMap.get(task.getId());
            if (detailedTask == null) continue;

            // Chụp snapshot CŨ
            ObjectNode beforeSnapshot = buildTaskSnapshot(detailedTask, detailedTask.getUserTasks());
            int currentVersion = detailedTask.getVersion() != null ? detailedTask.getVersion() : 1;

            detailedTask.setIsDeleted(false);
            detailedTask.setUpdatedAt(now);
            detailedTask.setUpdatedBy(currentUser);

            // Tính toán lại vị trí chỉ cho công việc gốc
            if (detailedTask.getId().equals(id)) {
                Optional<TaskEntity> lastTask;
                Integer parentId = (detailedTask.getParent() != null) ? detailedTask.getParent().getId() : null;
                Integer projectId = detailedTask.getProjects().getId();

                if (parentId != null) {
                    lastTask = taskRepository.findTopByParentIdAndIsDeletedFalseOrderByPositionDesc(parentId);
                } else {
                    lastTask = taskRepository.findTopByProjectsIdAndParentIsNullAndIsDeletedFalseOrderByPositionDesc(projectId);
                }
                double newPosition = lastTask.map(t -> t.getPosition() + 1.0).orElse(1.0);
                detailedTask.setPosition(newPosition);
            }

            // Tạo snapshot MỚI và delta
            ObjectNode afterSnapshot = buildTaskSnapshot(detailedTask, detailedTask.getUserTasks());
            Map<Integer, UserEntity> userMap = detailedTask.getUserTasks().stream()
                    .map(UserTaskEntity::getUsers).distinct().collect(Collectors.toMap(UserEntity::getId, u -> u));
            ArrayNode delta = generateDelta(beforeSnapshot, afterSnapshot, userMap);

            // Xác định nội dung log
            String action = detailedTask.getId().equals(id)
                    ? "Khôi phục công việc (và các công việc con)"
                    : "Công việc được khôi phục theo công việc cha";

            // Ghi lịch sử
            ObjectNode historyEntry = createHistoryEntry(detailedTask, action, delta, currentVersion + 1);
            ArrayNode history = (detailedTask.getHistory() != null && detailedTask.getHistory().isArray())
                    ? (ArrayNode) detailedTask.getHistory() : CommonUtils.MAPPER.createArrayNode();
            history.add(historyEntry);
            detailedTask.setHistory(history);
        }

        taskRepository.saveAll(detailedTaskMap.values());
    }

    // Cập nhật vị trí của các task parent
    @Transactional
    @Override
    public void updateTaskPosition(List<TaskDTO.UpdateTaskPositionRequest> requests) {
        if (requests == null || requests.isEmpty()) {
            return;
        }
        List<Integer> taskIds = requests.stream().map(TaskDTO.UpdateTaskPositionRequest::taskId).toList();
        Map<Integer, TaskEntity> taskMap = taskRepository.findAllById(taskIds)
                .stream().collect(Collectors.toMap(TaskEntity::getId, task -> task));

        for (TaskDTO.UpdateTaskPositionRequest req : requests) {
            TaskEntity task = taskMap.get(req.taskId());
            if (task != null) {
                task.setPosition(req.newPosition());
                task.setUpdatedAt(LocalDateTime.now());
                task.setUpdatedBy(CommonUtils.getCurrentUserName());
            }
        }
        taskRepository.saveAll(taskMap.values());
    }

    @Transactional
    @Override
    public void updateTaskStructure(Integer taskId, TaskDTO.UpdateTaskStructureRequest request) {
        TaskEntity taskToMove = taskRepository.findByIdWithDetails(taskId)
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Không tìm thấy Task ID: " + taskId));

        // Chụp snapshot trạng thái CŨ
        ObjectNode beforeSnapshot = buildTaskSnapshot(taskToMove, taskToMove.getUserTasks());
        int currentVersion = taskToMove.getVersion() != null ? taskToMove.getVersion() : 1;

        TaskEntity newParent = taskRepository.findById(request.newParentId())
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Không tìm thấy Parent Task ID mới: " + request.newParentId()));
        if (taskToMove.getParent() == null) {
            throw new APIException(ErrorEnum.INVALID_REQUEST, "Không thể di chuyển một task gốc. Task gốc chỉ có thể thay đổi vị trí với các task gốc khác.");
        }
        if (isMovingIntoItselfOrDescendant(taskToMove, newParent)) {
            throw new APIException(ErrorEnum.INVALID_REQUEST, "Không thể di chuyển một công việc vào chính nó hoặc vào một trong các công việc con của nó.");
        }

        int newHeading = newParent.getHeading() + 1;
        taskToMove.setParent(newParent);
        taskToMove.setPosition(request.newPosition());

        int headingDifference = newHeading - taskToMove.getHeading();
        if (headingDifference != 0) {
            updateHeadingsRecursively(taskToMove, headingDifference);
        } else {
            taskToMove.setUpdatedAt(LocalDateTime.now());
            taskToMove.setUpdatedBy(CommonUtils.getCurrentUserName());
        }

        // Chụp snapshot trạng thái MỚI và tạo delta
        ObjectNode afterSnapshot = buildTaskSnapshot(taskToMove, taskToMove.getUserTasks());
        Map<Integer, UserEntity> userMap = taskToMove.getUserTasks().stream()
                .map(UserTaskEntity::getUsers)
                .distinct()
                .collect(Collectors.toMap(UserEntity::getId, u -> u));
        ArrayNode delta = generateDelta(beforeSnapshot, afterSnapshot, userMap);

        if (!delta.isEmpty()) {
            ObjectNode historyEntry = createHistoryEntry(taskToMove, "Thay đổi cấu trúc công việc (di chuyển)", delta, currentVersion + 1);
            ArrayNode history = (taskToMove.getHistory() != null && taskToMove.getHistory().isArray())
                    ? (ArrayNode) taskToMove.getHistory()
                    : CommonUtils.MAPPER.createArrayNode();
            history.add(historyEntry);
            taskToMove.setHistory(history);
        }

        taskRepository.save(taskToMove);
    }

    @Transactional
    @Override
    public void updateTaskHeading(Integer taskId, Integer heading) {
        TaskEntity task = taskRepository.findById(taskId)
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Không tìm thấy Task ID: " + taskId));

        if (heading == null || heading < 0) {
            throw new APIException(ErrorEnum.INVALID_REQUEST, "Heading không được để trống hoặc nhỏ hơn 0.");
        }

        int oldHeading = task.getHeading() != null ? task.getHeading() : 0;
        int difference = heading - oldHeading;

        if (difference != 0) {
            updateHeadingsRecursively(task, difference);
        } else {
            if (heading == 1){
                task.setParent(null);
            }
            task.setUpdatedAt(LocalDateTime.now());
            task.setUpdatedBy(CommonUtils.getCurrentUserName());
        }
        taskRepository.save(task);
    }

    @Transactional
    @Override
    public void updateTaskPartInformation(Integer taskId, TaskDTO.UpdateTaskPartInformationRequest request) {
        TaskEntity task = taskRepository.findByIdWithDetails(taskId)
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Không tìm thấy Task ID: " + taskId));

        LocalDate finalStartDate = request.getStartDate() != null ? request.getStartDate() : task.getStartDate();
        LocalDate finalDeadline = request.getDeadline() != null ? request.getDeadline() : task.getDeadline();

        if (finalDeadline != null && finalStartDate != null && finalDeadline.isBefore(finalStartDate)) {
            throw new APIException(ErrorEnum.TASK_DEADLINE_BEFORE_START_DATE, "Deadline của công việc phải bằng hoặc sau ngày bắt đầu.");
        }
        // Chụp snapshot trạng thái CŨ (trước khi thay đổi)
        ObjectNode beforeSnapshot = buildTaskSnapshot(task, task.getUserTasks());
        int currentVersion = task.getVersion() != null ? task.getVersion() : 1;

//        if (request.getStartDate() != null) task.setStartDate(request.getStartDate());
//        if (request.getDeadline() != null) task.setDeadline(request.getDeadline());
        if (request.getNote() != null) task.setNote(request.getNote());

        // Chụp snapshot trạng thái MỚI và tạo delta so sánh
        ObjectNode afterSnapshot = buildTaskSnapshot(task, task.getUserTasks());

        // Lấy userMap cần thiết để tạo delta log
        Map<Integer, UserEntity> userMap = task.getUserTasks().stream()
                .map(UserTaskEntity::getUsers)
                .distinct()
                .collect(Collectors.toMap(UserEntity::getId, u -> u));
        ArrayNode delta = generateDelta(beforeSnapshot, afterSnapshot, userMap);

        if (!delta.isEmpty()) {
            task.setUpdatedAt(LocalDateTime.now());
            task.setUpdatedBy(CommonUtils.getCurrentUserName());

            // Tạo bản ghi lịch sử mới
            ObjectNode historyEntry = createHistoryEntry(task, "Cập nhật một phần thông tin", delta, currentVersion + 1);
            ArrayNode history = (task.getHistory() != null && task.getHistory().isArray())
                    ? (ArrayNode) task.getHistory()
                    : CommonUtils.MAPPER.createArrayNode();
            history.add(historyEntry);
            task.setHistory(history);

            taskRepository.save(task);
        } else {
            log.info("Không có thay đổi nào được phát hiện cho Task ID: {}. Không tạo bản ghi lịch sử.", taskId);
        }
    }

    // Lọc danh sách công việc theo các tiêu chí trong DTO
    @Override
    @Transactional
    public PaginatedResponse<TaskDTO.TaskListByProjectDTO> filterTasks(TaskDTO.TaskFilterRequest filter) {
        // 1. Bắt đầu với một Specification cơ sở (luôn lọc các task chưa xóa)
        Specification<TaskEntity> spec = Specification.where(TaskSpecifications.isNotDeleted());
        boolean hasUsers = !CollectionUtils.isEmpty(filter.getInvolvedUserIds());
        boolean hasRoles = !CollectionUtils.isEmpty(filter.getTaskRoleCodes());

        // Lắp ghép các điều kiện khác nếu chúng tồn tại trong request
        if (hasUsers && hasRoles) {
            // Trường hợp 1: Có cả user và role -> Lọc chính xác
            spec = spec.and(TaskSpecifications.hasUsersInRoles(filter.getInvolvedUserIds(), filter.getTaskRoleCodes()));
        } else if (hasUsers) {
            // Trường hợp 2: Chỉ có user -> Lọc tất cả task của user đó
            spec = spec.and(TaskSpecifications.isUserInvolved(filter.getInvolvedUserIds()));
        }
        if (filter.getDeadlineFrom() != null || filter.getDeadlineTo() != null) {
            spec = spec.and(TaskSpecifications.deadlineBetween(filter.getDeadlineFrom(), filter.getDeadlineTo()));
        }
        if (!CollectionUtils.isEmpty(filter.getStatuses())) {
            spec = spec.and(TaskSpecifications.hasStatusIn(filter.getStatuses()));
        }
        if (filter.getProjectId() != null) {
            spec = spec.and(TaskSpecifications.byProjectId(filter.getProjectId()));
        }
        // 2. Tạo đối tượng Pageable từ thông tin phân trang và sắp xếp trong DTO
        Sort sort = Sort.by(Sort.Direction.fromString(filter.getSortDir()), filter.getSortBy());
        Pageable pageable = PageRequest.of(filter.getPage(), filter.getSize(), sort);

        // 3. Gọi repository với specification và pageable
        Page<TaskEntity> taskPage = taskRepository.findAll(spec, pageable);

        // 4. Chuyển đổi Page<TaskEntity> thành danh sách DTO trả về
        // Tái sử dụng lại phương thức private đã có để convert
        List<TaskDTO.TaskListByProjectDTO> dtoList = convertTasksToDtoList(taskPage.getContent());

        // 5. Đóng gói vào PaginatedResponse
        return new PaginatedResponse<>(
                dtoList,
                taskPage.getNumber(),
                taskPage.getSize(),
                taskPage.getTotalElements(),
                taskPage.getTotalPages()
        );
    }

    @Override
    @Transactional(noRollbackFor = ApprovalPendingException.class)
    public void updateTaskStatus(Integer taskId, TaskDTO.UpdateTaskStatusRequest request) {
        Integer currentUserId = CommonUtils.getCurrentUserId();
        TaskEntity task = taskRepository.findByIdWithDetails(taskId)
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Không tìm thấy Task ID: " + taskId));

        if (task.getIsDeleted()) {
            throw new APIException(ErrorEnum.TASK_ALREADY_DELETED, "Công việc này đã được xóa trước đó.");
        }

        // --- BẮT ĐẦU LOGIC SỬA ĐỔI ---

        // Kiểm tra xem người dùng có phải là Giám đốc dự án không.
        boolean isProjectDirector = false;
        if (task.getProjects() != null) {
            isProjectDirector = projectPermissionRepository
                    .findByProjects_IdAndUsers_IdAndIsDeletedFalse(task.getProjects().getId(), currentUserId)
                    .map(p -> {
                        try {
                            Integer roleCode = Integer.parseInt(p.getRole());
                            return Objects.equals(roleCode, ProjectRoleEnum.PROJECT_DIRECTOR.getCode());
                        } catch (NumberFormatException e) {
                            return false;
                        }
                    }).orElse(false);
        }

        // Xác định các vai trò khác của người dùng đối với công việc này
        boolean isApprover = task.getUserTasks().stream()
                .anyMatch(ut -> ut.getUsers().getId().equals(currentUserId) && ut.getRole().equals(UserTaskEnum.APPROVER.getCode()));

        boolean isAssigneeOrTeamLead = task.getUserTasks().stream()
                .anyMatch(ut -> ut.getUsers().getId().equals(currentUserId) && ut.getRole().equals(UserTaskEnum.ASSIGNEE.getCode())) ||
                projectPermissionRepository.findByProjects_IdAndUsers_IdAndIsDeletedFalse(task.getProjects().getId(), currentUserId)
                        .map(p -> Objects.equals(Integer.parseInt(p.getRole()), ProjectRoleEnum.TEAM_LEAD.getCode()))
                        .orElse(false);


        ObjectNode beforeSnapshot = buildTaskSnapshot(task, task.getUserTasks());

        if (isApprover || isProjectDirector) {
            // Nếu là Approver hoặc Giám đốc dự án, cập nhật thẳng trạng thái
            log.info("User {} (Approver/Director) is directly updating status for task {}", currentUserId, taskId);

            String oldStatusDesc = TaskEnum.Status.getDescriptionByCode(task.getStatus());
            String newStatusDesc = TaskEnum.Status.getDescriptionByCode(request.newStatus());

            task.setStatus(request.newStatus());

            applicationEventPublisher.publishEvent(new TaskStatusChangedEvent(
                    this,
                    task.getId(),
                    oldStatusDesc,
                    newStatusDesc,
                    CommonUtils.getCurrentUserName(),
                    task.getProjects().getId()
            ));

            if (request.newStatus().equals(TaskEnum.Status.COMPLETED.getCode())) {
                task.setRequestStatus(ApprovalStatusEnum.APPROVED.getCode());
            }
            saveHistory(task, "Cập nhật trạng thái", beforeSnapshot);

        } else if (isAssigneeOrTeamLead) {
            // Nếu là Assignee hoặc Trưởng nhóm, phải gửi yêu cầu phê duyệt để hoàn thành
            log.info("User {} (Assignee/TeamLead) is updating status for task {}", currentUserId, taskId);
            if (request.newStatus().equals(TaskEnum.Status.COMPLETED.getCode())) {
                // Kích hoạt luồng phê duyệt
                if (task.getStatus().equals(TaskEnum.Status.COMPLETED.getCode())) {
                    throw new APIException(ErrorEnum.OPERATION_NOT_ALLOWED, "Công việc này đã được hoàn thành trước đó.");
                }
                if (TaskEnum.RequestStatus.PENDING.getCode().equals(task.getRequestStatus())) {
                    throw new APIException(ErrorEnum.OPERATION_NOT_ALLOWED, "Yêu cầu hoàn thành công việc này đang chờ duyệt.");
                }
                UserTaskEntity approverAssignment = task.getUserTasks().stream()
                        .filter(ut -> ut.getRole().equals(UserTaskEnum.APPROVER.getCode())).findFirst()
                        .orElseThrow(() -> new APIException(ErrorEnum.OPERATION_NOT_ALLOWED, "Công việc này chưa có người duyệt (Approver)."));

                ApprovalRequestEntity approvalRequest = createCompletionApprovalRequest(task, approverAssignment.getUsers());
                ApprovalRequestEntity savedRequest = approvalRequestRepository.save(approvalRequest);

                task.setRequestStatus(TaskEnum.RequestStatus.PENDING.getCode());
                saveHistory(task, "Gửi yêu cầu hoàn thành công việc", beforeSnapshot);

                applicationEventPublisher.publishEvent(new ApprovalRequestCreatedEvent(this, savedRequest.getId()));
                throw new ApprovalPendingException(savedRequest.getId());
            } else {
                // Nếu cập nhật sang các trạng thái khác (không phải COMPLETED), cho phép trực tiếp
                String oldStatusDesc = TaskEnum.Status.getDescriptionByCode(task.getStatus());
                String newStatusDesc = TaskEnum.Status.getDescriptionByCode(request.newStatus());

                task.setStatus(request.newStatus());

                applicationEventPublisher.publishEvent(new TaskStatusChangedEvent(
                        this,
                        task.getId(),
                        oldStatusDesc,
                        newStatusDesc,
                        CommonUtils.getCurrentUserName(),
                        task.getProjects().getId()
                ));

                saveHistory(task, "Cập nhật trạng thái", beforeSnapshot);
            }
        } else {
            throw new APIException(ErrorEnum.ACCESS_DENIED, "Bạn không có quyền cập nhật trạng thái cho công việc này.");
        }
    }


    // Cập nhật ghi chú cho task
    @Transactional
    @Override
    public void updateTaskNote(Integer taskId, TaskDTO.UpdateTaskNoteRequest request) {
        Integer currentUserId = CommonUtils.getCurrentUserId();
        UserEntity currentUser = userRepository.findById(currentUserId)
                .orElseThrow(() -> new APIException(ErrorEnum.UNAUTHORIZED, "Không thể xác thực người dùng."));

        TaskEntity task = taskRepository.findByIdWithDetails(taskId)
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Không tìm thấy Task ID: " + taskId));

        // Chụp snapshot trạng thái CŨ để ghi lịch sử
        ObjectNode beforeSnapshot = buildTaskSnapshot(task, task.getUserTasks());
        int currentVersion = task.getVersion() != null ? task.getVersion() : 1;

        // Lấy họ tên đầy đủ, nếu không có thì dùng username
        String fullName = CommonUtil.generateFullName(currentUser.getUserInfo());
        String prefix = (fullName != null && !fullName.isBlank())
                ? fullName + ": "
                : currentUser.getUsername() + ": ";

        // Tạo nội dung ghi chú mới
        String newNote = prefix + request.note();

        // Cập nhật ghi chú cho task
        task.setNote(newNote);

        // Cập nhật thông tin và lưu lịch sử
        saveHistory(task, "Cập nhật ghi chú", beforeSnapshot);

        log.info("User '{}' updated note for task ID {}.", currentUser.getUsername(), taskId);
    }

    @Override
    @Transactional
    public void revertTaskStatusToAssigned(Integer taskId) {
        TaskEntity task = taskRepository.findByIdWithDetails(taskId)
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Không tìm thấy Task ID: " + taskId));

        // Chụp snapshot trạng thái CŨ để ghi lịch sử
        ObjectNode beforeSnapshot = buildTaskSnapshot(task, task.getUserTasks());

        // Lấy ra các mã trạng thái cần so sánh
        Integer completedStatus = TaskEnum.Status.COMPLETED.getCode();
        Integer approvedStatus = TaskEnum.RequestStatus.APPROVED.getCode();

        if (!completedStatus.equals(task.getStatus()) || !approvedStatus.equals(task.getRequestStatus())) {
            throw new APIException(ErrorEnum.OPERATION_NOT_ALLOWED, "Chỉ có thể hoàn tác công việc đã ở trạng thái 'Hoàn thành' và đã được 'Phê duyệt'.");
        }

        // Cập nhật trạng thái về ASSIGNED
        task.setStatus(TaskEnum.Status.ASSIGNED.getCode());
        task.setRequestStatus(null); // Đặt lại trạng thái yêu cầu

        // Lưu lịch sử thay đổi
        saveHistory(task, "Hoàn tác trạng thái về 'Đã giao'", beforeSnapshot);

        log.info("Reverted status of Task ID {} to 'Đã giao'.", taskId);
    }

    // ============= THREAD ISOLATED TO UPDATE OVERDUE TASKS =============
    /**
     * Tác vụ này sẽ tự động chạy vào lúc 0:00 AM mỗi ngày.
     * Nó tìm các task đã quá hạn và cập nhật trạng thái của chúng thành "Chậm tiến độ".
     */
//    @Scheduled(cron = "0 0 0 * * *")
//    @Transactional
//    public void updateOverdueTaskStatus() {
//        log.info("Bắt đầu tác vụ tự động cập nhật trạng thái task trễ hạn...");
//
//        // Các trạng thái không bị ảnh hưởng bởi việc trễ hạn
//        final List<Integer> excludedStatuses = Arrays.asList(
//                TaskEnum.Status.COMPLETED.getCode(),
//                TaskEnum.Status.ON_HOLD.getCode(),
//                TaskEnum.Status.BEHIND_SCHEDULE.getCode() // Tránh cập nhật lại những task đã bị chậm
//        );
//
//        // Tìm tất cả các task thỏa mãn điều kiện
//        List<TaskEntity> tasksToUpdate = taskRepository.findUpdatableOverdueTasks(LocalDate.now(), excludedStatuses);
//
//        if (tasksToUpdate.isEmpty()) {
//            log.info("Không có task nào cần cập nhật. Kết thúc tác vụ.");
//            return;
//        }
//
//        log.info("Tìm thấy {} task cần cập nhật trạng thái thành 'Chậm tiến độ'.", tasksToUpdate.size());
//
//        final Integer behindScheduleCode = TaskEnum.Status.BEHIND_SCHEDULE.getCode();
//        final LocalDateTime now = LocalDateTime.now();
//
//        for (TaskEntity task : tasksToUpdate) {
//            String oldStatus = TaskEnum.Status.getDescriptionByCode(task.getStatus());
//
//            // Ghi lại lịch sử thay đổi
//            ObjectNode historyEntry = CommonUtils.MAPPER.createObjectNode();
//            historyEntry.put("action", "Tự động cập nhật trạng thái do quá hạn");
//            historyEntry.put("actor", "SYSTEM_SCHEDULER");
//            historyEntry.put("timestamp", now.toString());
//            historyEntry.put("fromStatus", oldStatus);
//            historyEntry.put("toStatus", TaskEnum.Status.getDescriptionByCode(behindScheduleCode));
//            task.setHistory(CommonUtils.appendHistory(task.getHistory(), historyEntry));
//
//            // Cập nhật trạng thái và thông tin
//            task.setStatus(behindScheduleCode);
//            task.setUpdatedAt(now);
//            task.setUpdatedBy("SYSTEM_SCHEDULER");
//        }
//
//        // Lưu tất cả các thay đổi vào DB trong một lần
//        taskRepository.saveAll(tasksToUpdate);
//        log.info("Đã cập nhật thành công {} task. Tác vụ hoàn tất.", tasksToUpdate.size());
//    }

    // ============= PRIVATE HELPER METHODS =============
    private List<TaskDTO.TaskListByProjectDTO> convertTasksToDtoList(List<TaskEntity> tasks) {
        if (tasks.isEmpty()) {
            return Collections.emptyList();
        }
        List<Integer> taskIds = tasks.stream().map(TaskEntity::getId).collect(Collectors.toList());
        List<UserTaskEntity> userTasks = userTaskRepository.findByTasks_IdIn(taskIds);

        Map<Integer, List<UserTaskEntity>> userTasksByTaskId = userTasks.stream()
                .collect(Collectors.groupingBy(ut -> ut.getTasks().getId()));

        Set<Integer> parentIdsWithChildren = taskRepository.findParentIdsWithChildren(taskIds);

        // Tính toán tiến độ cho các task cha
        Map<Integer, ProgressData> progressMap = new HashMap<>();
        List<Object[]> counts = taskRepository.getSubTaskCountsForParents(taskIds);

        for (Object[] row : counts) {
            Integer parentId = (Integer) row[0];
            Integer status = (Integer) row[1];
            long count = (long) row[2];

            ProgressData data = progressMap.computeIfAbsent(parentId, k -> new ProgressData());
            data.total += count;
            if (TaskEnum.Status.COMPLETED.getCode().equals(status)) {
                data.completed += count;
            }
        }

        return tasks.stream().map(task -> {
            List<TaskDTO.UserRelatedDTO> relatedUsers = userTasksByTaskId
                    .getOrDefault(task.getId(), Collections.emptyList())
                    .stream()
                    .map(ut -> {

                        UserEntity user = ut.getUsers();
                        if (user == null) {
                            log.warn("UserTaskEntity có ID {} đang tham chiếu đến một user null. Bỏ qua.", ut.getId());
                            return null;
                        }
                        String fullName = CommonUtil.generateFullName(user.getUserInfo());
                        String nameToUse = (fullName != null && !fullName.isBlank()) ? fullName : "User này chưa điền thông tin cá nhân";

                        return TaskDTO.UserRelatedDTO.builder()
                                .userId(user.getId())
                                .username(user.getUsername())
                                .fullName(nameToUse)
                                .role(ut.getRole())
                                .roleName(getRoleName(ut.getRole()))
                                .avatarUrl(user.getAvatarUrl())
                                .build();
                    })
                    .collect(Collectors.toList());

            boolean hasChildren = parentIdsWithChildren.contains(task.getId());

            ProgressData data = progressMap.getOrDefault(task.getId(), new ProgressData());
            String projectCode = "N/A";
            String projectName = "Không có dự án";

            if (task.getProjects() != null) {
                // Nếu có, kiểm tra và gán giá trị, nếu trường con là null thì dùng giá trị mặc định
                projectName = (task.getProjects().getName() != null) ? task.getProjects().getName() : "NO_NAME";
                projectCode = (task.getProjects().getCode() != null) ? task.getProjects().getCode() : "NO_CODE";
            }

            String taskKeyString = projectCode + "-" + (task.getTaskKey() != null ? task.getTaskKey() : "NO_KEY");

            return TaskDTO.TaskListByProjectDTO.builder()
                    .id(task.getId())
                    .key(taskKeyString)
                    .heading(task.getHeading())
                    .totalSubTasks((int) data.total)
                    .completedSubTasks((int) data.completed)
                    .title(task.getTitle())
                    .status(TaskEnum.Status.getDescriptionByCode(task.getStatus()))
                    .note(task.getNote())
                    .startDate(task.getStartDate())
                    .deadline(task.getDeadline())
                    .position(task.getPosition())
                    .requestStatus(TaskEnum.RequestStatus.getDescriptionByCode(task.getRequestStatus()))
                    .createdAt(task.getCreatedAt())
                    .createdBy(task.getCreatedBy())
                    .updatedAt(task.getUpdatedAt())
                    .updatedBy(task.getUpdatedBy())
                    .version(task.getVersion())
                    .projectName(projectName)
                    .isDeleted(task.getIsDeleted())
                    .relatedUsers(relatedUsers)
                    .hasChildren(hasChildren)
                    .build();
        }).collect(Collectors.toList());
    }
    // Lớp nội bộ để lưu trữ dữ liệu tiến độ tạm thời
    private static class ProgressData {
        long completed = 0;
        long total = 0;
    }

    // Thêm UserTask nếu userId không null
    private void addUserTaskIfPresent(Integer userId, TaskEntity task, UserTaskEnum userTaskEnum) {
        if (userId != null) {
            // Chỉ thêm vào collection trong bộ nhớ
            UserEntity user = userRepository.findById(userId)
                    .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Không tìm thấy UserId: " + userId));
            //Thêm trực tiếp vào collection của task cha
            task.getUserTasks().add(new UserTaskEntity(null, user, task, userTaskEnum.getCode()));
        }
    }

    // Thêm mảng các UserTask cho danh sách người tham gia vào task
    private void addUserTasks(List<Integer> userIds, TaskEntity task, UserTaskEnum role, Map<Integer, UserEntity> userMap) {
        if (userIds != null && !userIds.isEmpty()) {
            for (Integer userId : userIds) {
                UserEntity user = userMap.get(userId);
                if (user != null) {
                    task.getUserTasks().add(new UserTaskEntity(null, user, task, role.getCode()));
                }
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

    // Ghi lại log vào phân công lịch sử task
    private void logUserAssignmentChange(TaskEntity task, ObjectNode oldAssignmentsSnap) {
        List<UserTaskEntity> newUserTasks = userTaskRepository.findByTasks_Id(task.getId());
        ObjectNode newAssignmentsSnap = CommonUtils.toUserAssignmentsSnapshot(newUserTasks);

        if (!oldAssignmentsSnap.equals(newAssignmentsSnap)) {
            ObjectNode historyEntry = CommonUtils.MAPPER.createObjectNode();
            historyEntry.put("action", "Cập nhật phân công người dùng");
            historyEntry.put("actor", CommonUtils.getCurrentUserName());
            historyEntry.put("timestamp", LocalDateTime.now().toString());
            historyEntry.set("from", oldAssignmentsSnap);
            historyEntry.set("to", newAssignmentsSnap);
            task.setHistory(CommonUtils.appendHistory(task.getHistory(), historyEntry));
            taskRepository.save(task); // Lưu lại task với history mới
        }
    }

    // Kiểm tra xem có đang di chuyển task vào chính nó hoặc một trong các task con của nó không
    private boolean isMovingIntoItselfOrDescendant(TaskEntity taskToMove, TaskEntity newParent) {
        if (taskToMove.getId().equals(newParent.getId())) {
            return true;
        }
        TaskEntity current = newParent;
        while (current.getParent() != null) {
            if (current.getParent().getId().equals(taskToMove.getId())) {
                return true;
            }
            current = current.getParent();
        }
        return false;
    }

    // Cập nhật heading cho task và tất cả các task con của nó
    private void updateHeadingsRecursively(TaskEntity task, int difference) {
        int currentHeading = task.getHeading() != null ? task.getHeading() : 0;
        task.setHeading(currentHeading + difference);
        task.setUpdatedAt(LocalDateTime.now());
        task.setUpdatedBy(CommonUtils.getCurrentUserName());

        List<TaskEntity> children = taskRepository.findByParentIdAndIsDeletedFalseOrderByPositionAsc(task.getId());

        if (children != null && !children.isEmpty()) {
            for (TaskEntity child : children) {
                updateHeadingsRecursively(child, difference);
            }
            taskRepository.saveAll(children);
        }
    }

    // Phương thức đệ quy để thu thập tất cả các task cần xóa
    private void collectTasksToDeleteRecursively(TaskEntity task, List<TaskEntity> tasksToDelete) {
        tasksToDelete.add(task);
        List<TaskEntity> children = taskRepository.findByParentIdAndIsDeletedFalseOrderByPositionAsc(task.getId());
        for (TaskEntity child : children) {
            collectTasksToDeleteRecursively(child, tasksToDelete);
        }
    }

    // Lấy breadcrumbs cho task bằng cách đi ngược từ task hiện tại đến task gốc
    private List<TaskDTO.TaskBreadcrumbItem> getTaskBreadcrumbs(TaskEntity task) {
        LinkedList<TaskDTO.TaskBreadcrumbItem> breadcrumbs = new LinkedList<>();
        TaskEntity currentTask = task;
        while (currentTask != null) {
            String taskKeyString = currentTask.getProjects().getCode() + "-" + currentTask.getTaskKey();
            breadcrumbs.addFirst(new TaskDTO.TaskBreadcrumbItem(currentTask.getId(), taskKeyString, currentTask.getTitle()));
            currentTask = currentTask.getParent();
        }
        return new ArrayList<>(breadcrumbs);
    }

    /**
     * Tạo một bản ghi lịch sử (History Entry) hoàn chỉnh.
     * @param task Công việc đang được thay đổi.
     * @param action Mô tả hành động (ví dụ: "Tạo mới công việc").
     * @param deltaNode Một ArrayNode chứa các thay đổi chi tiết (delta). Có thể là null.
     * @return Một ObjectNode đại diện cho một bản ghi lịch sử.
     */
    private ObjectNode createHistoryEntry(TaskEntity task, String action, ArrayNode deltaNode, int versionToLog) {
        UserEntity currentUser = null;
        Integer currentUserId = CommonUtils.getCurrentUserId();
        if (currentUserId != null) {
            currentUser = userRepository.findById(currentUserId).orElse(null);
        }

        String avatarUrl = (currentUser != null) ? currentUser.getAvatarUrl() : null;
        String changedBy = (currentUser != null) ? currentUser.getUsername() : "NOT_FOUND";

        AuditDTO.TaskHistoryEntry dto = new AuditDTO.TaskHistoryEntry(
                task.getId(),
                task.getProjects().getCode() + "-" + task.getTaskKey(),
                versionToLog,
                action,
                changedBy,
                avatarUrl,
                LocalDateTime.now().toString(),
                buildTaskSnapshot(task, task.getUserTasks()),
                deltaNode != null ? deltaNode : CommonUtils.MAPPER.createArrayNode()
        );

        return CommonUtils.MAPPER.valueToTree(dto);
    }

    // Phương thức nạp chồng (overloaded) mới để xử lý cho các tiến trình bất đồng bộ
    private ObjectNode createHistoryEntry(TaskEntity task, String action, ArrayNode deltaNode, int versionToLog, UserEntity actor) {
        String avatarUrl = (actor != null) ? actor.getAvatarUrl() : null;
        String changedBy = (actor != null) ? actor.getUsername() : "NOT_FOUND";

        AuditDTO.TaskHistoryEntry dto = new AuditDTO.TaskHistoryEntry(
                task.getId(),
                task.getProjects().getCode() + "-" + task.getTaskKey(),
                versionToLog,
                action,
                changedBy,
                avatarUrl,
                LocalDateTime.now().toString(),
                buildTaskSnapshot(task, task.getUserTasks()),
                deltaNode != null ? deltaNode : CommonUtils.MAPPER.createArrayNode()
        );

        return CommonUtils.MAPPER.valueToTree(dto);
    }

    private void saveHistory(TaskEntity task, String action, ObjectNode beforeSnapshot) {
        ObjectNode afterSnapshot = buildTaskSnapshot(task, task.getUserTasks());
        Map<Integer, UserEntity> userMap = task.getUserTasks().stream().map(UserTaskEntity::getUsers).distinct().collect(Collectors.toMap(UserEntity::getId, u -> u));
        ArrayNode delta = generateDelta(beforeSnapshot, afterSnapshot, userMap);

        if (!delta.isEmpty()) {
            int currentVersion = task.getVersion() != null ? task.getVersion() : 1;
            task.setUpdatedAt(LocalDateTime.now());
            task.setUpdatedBy(CommonUtils.getCurrentUserName());
            ObjectNode historyEntry = createHistoryEntry(task, action, delta, currentVersion + 1);
            ArrayNode history = (task.getHistory() != null && task.getHistory().isArray()) ? (ArrayNode) task.getHistory() : CommonUtils.MAPPER.createArrayNode();
            history.add(historyEntry);
            task.setHistory(history);
            taskRepository.save(task);
        }
    }

    // Xây dựng một snapshot của task để lưu vào lịch sử
    private ObjectNode buildTaskSnapshot(TaskEntity task, Set<UserTaskEntity> userTasks) {
        ObjectNode snapshot = CommonUtils.MAPPER.createObjectNode();
        if (task == null) return snapshot;

        snapshot.put("id", task.getId());
        snapshot.put("parentId", task.getParent() != null ? task.getParent().getId() : null);
        snapshot.put("projectId", task.getProjects() != null ? task.getProjects().getId() : null);
        snapshot.put("heading", task.getHeading());
        snapshot.put("title", task.getTitle());
        snapshot.put("content", task.getContent());
        snapshot.put("status", task.getStatus());
        snapshot.put("note", task.getNote());
        if (task.getStartDate() != null) snapshot.put("startDate", task.getStartDate().toString());
        if (task.getDeadline() != null) snapshot.put("deadline", task.getDeadline().toString());
        snapshot.put("requestStatus", task.getRequestStatus());
        snapshot.put("description", task.getDescription());
        snapshot.put("isDeleted", task.getIsDeleted());
        snapshot.put("position", task.getPosition());
        snapshot.put("taskKey", task.getTaskKey());

        // Lấy ID cho từng vai trò
        ArrayNode assignerIds = snapshot.putArray("assignerIds");
        userTasks.stream()
                .filter(ut -> ut.getRole().equals(UserTaskEnum.ASSIGNER.getCode()))
                .forEach(ut -> assignerIds.add(ut.getUsers().getId()));

        ArrayNode assigneeIds = snapshot.putArray("assigneeIds");
        userTasks.stream()
                .filter(ut -> ut.getRole().equals(UserTaskEnum.ASSIGNEE.getCode()))
                .forEach(ut -> assigneeIds.add(ut.getUsers().getId()));

        ArrayNode approverIds = snapshot.putArray("approverIds");
        userTasks.stream()
                .filter(ut -> ut.getRole().equals(UserTaskEnum.APPROVER.getCode()))
                .forEach(ut -> approverIds.add(ut.getUsers().getId()));

        ArrayNode observerIds = snapshot.putArray("observerIds");
        userTasks.stream()
                .filter(ut -> ut.getRole().equals(UserTaskEnum.OBSERVER.getCode()))
                .forEach(ut -> observerIds.add(ut.getUsers().getId()));

        return snapshot;
    }

    /**
     * Tự động so sánh tất cả các trường giữa hai snapshot và tạo ra mảng delta.
     * @param before Snapshot trước khi thay đổi.
     * @param after Snapshot sau khi thay đổi.
     * @return Một ArrayNode chứa các đối tượng mô tả sự thay đổi.
     */
    private ArrayNode generateDelta(ObjectNode before, ObjectNode after, Map<Integer, UserEntity> userMap) {
        ArrayNode delta = CommonUtils.MAPPER.createArrayNode();

        // Các trường hệ thống không cần ghi nhận vào delta (vì chúng không thay đổi hoặc không có ý nghĩa với người dùng)
        Set<String> fieldsToIgnore = Set.of("id", "projectId", "taskKey");

        // Lấy tất cả tên trường có trong cả hai snapshot để đảm bảo không bỏ sót
        Set<String> allFieldNames = new HashSet<>();
        before.fieldNames().forEachRemaining(allFieldNames::add);
        after.fieldNames().forEachRemaining(allFieldNames::add);

        // Sắp xếp để delta luôn có thứ tự nhất quán
        allFieldNames.stream()
                .filter(fieldName -> !fieldsToIgnore.contains(fieldName)) // Lọc bỏ các trường không cần thiết
                .forEach(fieldName -> {
                    JsonNode beforeValueNode = before.get(fieldName);
                    JsonNode afterValueNode = after.get(fieldName);

                    boolean isUserList = Set.of("assignerIds", "assigneeIds", "approverIds", "observerIds").contains(fieldName);

                    if (isUserList) {
                        Set<Integer> beforeIds = jsonArrayToIdSet(beforeValueNode);
                        Set<Integer> afterIds = jsonArrayToIdSet(afterValueNode);

                        if (!beforeIds.equals(afterIds)) {
                            ObjectNode change = CommonUtils.MAPPER.createObjectNode();
                            change.put("field", fieldName);
                            change.put("from", idSetToUserString(beforeIds, userMap));
                            change.put("to", idSetToUserString(afterIds, userMap));
                            delta.add(change);
                        }
                    } else {
                        String beforeValue = (beforeValueNode == null || beforeValueNode.isNull()) ? "" : beforeValueNode.asText("");
                        String afterValue = (afterValueNode == null || afterValueNode.isNull()) ? "" : afterValueNode.asText("");

                        if (!Objects.equals(beforeValue, afterValue)) {
                            ObjectNode change = CommonUtils.MAPPER.createObjectNode();
                            change.put("field", fieldName);
                            change.put("from", beforeValue);
                            change.put("to", afterValue);
                            delta.add(change);
                        }
                    }
                });

        return delta;
    }

    private Set<Integer> jsonArrayToIdSet(JsonNode node) {
        if (node == null || !node.isArray()) {
            return Collections.emptySet();
        }
        Set<Integer> set = new HashSet<>();
        for (JsonNode idNode : node) {
            set.add(idNode.asInt());
        }
        return set;
    }

    private String idSetToUserString(Set<Integer> ids, Map<Integer, UserEntity> userMap) {
        if (ids == null || ids.isEmpty()) {
            return "";
        }
        return ids.stream()
                .map(id -> {
                    UserEntity user = userMap.get(id);
                    // Xử lý trường hợp không tìm thấy user trong map
                    if (user == null) {
                        return "UnknownUser(" + id + ",unknown)";
                    }
                    // Sử dụng hàm tiện ích để lấy họ tên đầy đủ
                    String fullName = CommonUtil.generateFullName(user.getUserInfo());
                    // Nếu không có họ tên, dùng tạm username
                    if (fullName == null || fullName.isBlank()) {
                        fullName = "Người dùng chưa điền thông tin cá nhân";
                    }
                    return String.format("%s(%d,%s)",
                            fullName,
                            user.getId(),
                            user.getUsername());
                })
                .sorted() // Sắp xếp để output luôn nhất quán
                .collect(Collectors.joining(", "));
    }

    // Thu thập tất cả các task đã bị xóa để phục hồi
    private void collectTasksToRestoreRecursively(TaskEntity task, List<TaskEntity> tasksToRestore) {
        tasksToRestore.add(task);
        // Sử dụng phương thức repository mới để tìm các con đã bị xóa
        List<TaskEntity> children = taskRepository.findByParentIdAndIsDeletedTrueOrderByPositionAsc(task.getId());
        for (TaskEntity child : children) {
            collectTasksToRestoreRecursively(child, tasksToRestore);
        }
    }


    private ApprovalRequestEntity createCompletionApprovalRequest(TaskEntity task, UserEntity approver) {
        ObjectNode payload = CommonUtils.MAPPER.createObjectNode();
        payload.put("taskId", task.getId());
        payload.put("finalStatus", TaskEnum.Status.COMPLETED.getCode());

        return ApprovalRequestEntity.builder()
                .requestType("TASK")
                .description("Yêu cầu xác nhận hoàn thành công việc: " + task.getProjects().getCode() + "-" + task.getTaskKey() + " - " + task.getTitle())
                .status(ApprovalStatusEnum.PENDING.getCode())
                .payload(payload)
                .payloadClassName(TaskDTO.UpdateTaskStatusRequest.class.getName())
                .targetMethodName("updateTaskStatus")
                .requesterId(CommonUtils.getCurrentUserId())
                .requesterUsername(CommonUtils.getCurrentUserName())
                .assigneeId(approver.getId())
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .history(CommonUtils.MAPPER.createArrayNode())
                .build();
    }

    /**
     * Lắng nghe sự kiện sau khi một yêu cầu được CHẤP THUẬN.
     * Cập nhật trạng thái của Task thành COMPLETED.
     */
    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void handleTaskCompletionApproval(ApprovalExecutedEvent event) {
        ApprovalRequestEntity request = event.getRequest();
        if (!"TASK".equals(request.getRequestType())) {
            return;
        }

        JsonNode payload = request.getPayload();
        if (payload == null || !payload.has("taskId")) {
            log.error("Approval request {} for TASK is missing 'taskId' in payload.", request.getId());
            return;
        }

        Integer taskId = payload.get("taskId").asInt();
        TaskEntity task = taskRepository.findByIdWithDetails(taskId).orElse(null);

        if (task == null) {
            log.error("Task with ID {} from approved request {} not found.", taskId, request.getId());
            return;
        }

        // Chụp snapshot TRƯỚC khi thay đổi
        ObjectNode beforeSnapshot = buildTaskSnapshot(task, task.getUserTasks());

        String oldStatusDesc = TaskEnum.Status.getDescriptionByCode(task.getStatus());

        // 1. Thực hiện thay đổi nghiệp vụ chính
        task.setStatus(payload.get("finalStatus").asInt());
        task.setRequestStatus(TaskEnum.RequestStatus.APPROVED.getCode());
        task.setUpdatedAt(LocalDateTime.now());
        task.setUpdatedBy(request.getProcessedByUsername());

        String newStatusDesc = TaskEnum.Status.getDescriptionByCode(task.getStatus()); // Lấy trạng thái mới

        // 2. Lưu lại thay đổi nghiệp vụ ngay lập tức (quan trọng!)
        TaskEntity updatedTask = taskRepository.save(task);

        applicationEventPublisher.publishEvent(new TaskStatusChangedEvent(
                this,
                updatedTask.getId(),
                oldStatusDesc,
                newStatusDesc,
//                updatedTask.getCompletionPercentage(),
                request.getProcessedByUsername(),
                updatedTask.getProjects().getId()
        ));

        // 3. Tạo và lưu lịch sử (dựa trên trạng thái trước và sau khi save)
        ObjectNode afterSnapshot = buildTaskSnapshot(updatedTask, updatedTask.getUserTasks());
        Map<Integer, UserEntity> userMap = updatedTask.getUserTasks().stream().map(UserTaskEntity::getUsers).distinct().collect(Collectors.toMap(UserEntity::getId, u -> u));
        ArrayNode delta = generateDelta(beforeSnapshot, afterSnapshot, userMap);

        if (!delta.isEmpty()) {
            UserEntity approver = userRepository.findById(request.getProcessedById()).orElse(null);
            ObjectNode historyEntry = createHistoryEntry(updatedTask, "Công việc được xác nhận hoàn thành", delta, updatedTask.getVersion(), approver);
            ArrayNode history = (updatedTask.getHistory() != null && updatedTask.getHistory().isArray()) ? (ArrayNode) updatedTask.getHistory() : CommonUtils.MAPPER.createArrayNode();
            history.add(historyEntry);
            updatedTask.setHistory(history);
            taskRepository.save(updatedTask); // Lưu lại lần nữa để cập nhật history
        }

        log.info("Successfully updated status for Task ID {} to COMPLETED after approval.", taskId);
    }

    /**
     * Lắng nghe sự kiện sau khi một yêu cầu bị TỪ CHỐI.
     * Cập nhật requestStatus của Task thành REJECTED.
     */
    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void handleTaskCompletionRejection(ApprovalRejectedEvent event) {
        ApprovalRequestEntity request = event.getRequest();
        if (!"TASK".equals(request.getRequestType())) {
            return;
        }

        JsonNode payload = request.getPayload();
        if (payload == null || !payload.has("taskId")) {
            log.error("Approval request {} for TASK is missing 'taskId' in payload.", request.getId());
            return;
        }

        Integer taskId = payload.get("taskId").asInt();
        TaskEntity task = taskRepository.findByIdWithDetails(taskId).orElse(null);

        if (task == null) {
            log.error("Task with ID {} from rejected request {} not found.", taskId, request.getId());
            return;
        }

        // Chụp snapshot TRƯỚC khi thay đổi
        ObjectNode beforeSnapshot = buildTaskSnapshot(task, task.getUserTasks());

        // 1. Thực hiện thay đổi nghiệp vụ chính
        task.setRequestStatus(TaskEnum.RequestStatus.REJECTED.getCode());
        task.setUpdatedAt(LocalDateTime.now());
        task.setUpdatedBy(request.getProcessedByUsername());

        // 2. Lưu lại thay đổi nghiệp vụ ngay lập tức (quan trọng!)
        TaskEntity updatedTask = taskRepository.save(task);

        // 3. Tạo và lưu lịch sử
        ObjectNode afterSnapshot = buildTaskSnapshot(updatedTask, updatedTask.getUserTasks());
        Map<Integer, UserEntity> userMap = updatedTask.getUserTasks().stream().map(UserTaskEntity::getUsers).distinct().collect(Collectors.toMap(UserEntity::getId, u -> u));
        ArrayNode delta = generateDelta(beforeSnapshot, afterSnapshot, userMap);

        if (!delta.isEmpty()) {
            UserEntity rejecter = userRepository.findById(request.getProcessedById()).orElse(null);
            ObjectNode historyEntry = createHistoryEntry(updatedTask, "Yêu cầu hoàn thành công việc bị từ chối", delta, updatedTask.getVersion(), rejecter);
            ArrayNode history = (updatedTask.getHistory() != null && updatedTask.getHistory().isArray()) ? (ArrayNode) updatedTask.getHistory() : CommonUtils.MAPPER.createArrayNode();
            history.add(historyEntry);
            updatedTask.setHistory(history);
            taskRepository.save(updatedTask);
        }

        log.info("Successfully updated requestStatus for Task ID {} to REJECTED.", taskId);
    }

    /**
     * Lắng nghe sự kiện sau khi một yêu cầu bị hủy.
     * Cập nhật requestStatus của Task thành CANCELED.
     */
    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void handleTaskCompletionCancellation(ApprovalCancelledEvent event) {
        ApprovalRequestEntity request = event.getRequest();
        if (!"TASK".equals(request.getRequestType())) {
            return;
        }

        JsonNode payload = request.getPayload();
        if (payload == null || !payload.has("taskId")) {
            log.error("Approval request {} for TASK is missing 'taskId' in payload.", request.getId());
            return;
        }

        Integer taskId = payload.get("taskId").asInt();
        TaskEntity task = taskRepository.findByIdWithDetails(taskId).orElse(null);

        if (task == null) {
            log.error("Task with ID {} from canceled request {} not found.", taskId, request.getId());
            return;
        }

        // Chụp snapshot TRƯỚC khi thay đổi
        ObjectNode beforeSnapshot = buildTaskSnapshot(task, task.getUserTasks());

        // 1. Thực hiện thay đổi nghiệp vụ chính
        task.setRequestStatus(TaskEnum.RequestStatus.CANCELED.getCode());
        task.setUpdatedAt(LocalDateTime.now());
        task.setUpdatedBy(request.getProcessedByUsername());

        // 2. Lưu lại thay đổi nghiệp vụ ngay lập tức (quan trọng!)
        TaskEntity updatedTask = taskRepository.save(task);

        // 3. Tạo và lưu lịch sử
        ObjectNode afterSnapshot = buildTaskSnapshot(updatedTask, updatedTask.getUserTasks());
        Map<Integer, UserEntity> userMap = updatedTask.getUserTasks().stream().map(UserTaskEntity::getUsers).distinct().collect(Collectors.toMap(UserEntity::getId, u -> u));
        ArrayNode delta = generateDelta(beforeSnapshot, afterSnapshot, userMap);

        if (!delta.isEmpty()) {
            UserEntity rejecter = userRepository.findById(request.getProcessedById()).orElse(null);
            ObjectNode historyEntry = createHistoryEntry(updatedTask, "Yêu cầu hoàn thành công việc bị hủy", delta, updatedTask.getVersion(), rejecter);
            ArrayNode history = (updatedTask.getHistory() != null && updatedTask.getHistory().isArray()) ? (ArrayNode) updatedTask.getHistory() : CommonUtils.MAPPER.createArrayNode();
            history.add(historyEntry);
            updatedTask.setHistory(history);
            taskRepository.save(updatedTask);
        }

        log.info("Successfully updated requestStatus for Task ID {} to Canceled.", taskId);
    }
}