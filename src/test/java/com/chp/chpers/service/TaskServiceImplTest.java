//package com.chp.chpers.service;
//
//import com.chp.chpers.common.constant.TaskEnum;
//import com.chp.chpers.common.constant.UserTaskEnum;
//import com.chp.chpers.common.event.approval.ApprovalExecutedEvent;
//import com.chp.chpers.common.event.approval.ApprovalRejectedEvent;
//import com.chp.chpers.common.exception.APIException;
//import com.chp.chpers.common.exception.ApprovalPendingException;
//import com.chp.chpers.dto.TaskDTO;
//import com.chp.chpers.entity.*;
//import com.chp.chpers.repository.*;
//import com.chp.chpers.service.impl.TaskServiceImpl;
//import com.chp.chpers.util.CommonUtils;
//import org.junit.jupiter.api.BeforeEach;
//import org.junit.jupiter.api.DisplayName;
//import org.junit.jupiter.api.Nested;
//import org.junit.jupiter.api.Test;
//import org.junit.jupiter.api.extension.ExtendWith;
//import org.mockito.*;
//import org.mockito.junit.jupiter.MockitoExtension;
//import org.springframework.context.ApplicationEventPublisher;
//
//import java.time.LocalDate;
//import java.util.Collections;
//import java.util.HashSet;
//import java.util.List;
//import java.util.Optional;
//
//import static org.junit.jupiter.api.Assertions.*;
//import static org.mockito.ArgumentMatchers.any;
//import static org.mockito.ArgumentMatchers.anyInt;
//import static org.mockito.Mockito.*;
//
//@ExtendWith(MockitoExtension.class)
//@DisplayName("Kiểm thử cho TaskServiceImpl")
//class TaskServiceImplTest {
//
//    @InjectMocks
//    private TaskServiceImpl taskService;
//
//    @Mock
//    private TaskRepository taskRepository;
//    @Mock
//    private UserTaskRepository userTaskRepository;
//    @Mock
//    private ProjectRepository projectRepository;
//    @Mock
//    private UserRepository userRepository;
//    @Mock
//    private ApprovalRequestRepository approvalRequestRepository;
//    @Mock
//    private ApplicationEventPublisher applicationEventPublisher;
//
//    private UserEntity user;
//    private ProjectEntity project;
//    private TaskEntity parentTask;
//
//    @BeforeEach
//    void setup() {
//        user = new UserEntity();
//        user.setId(1);
//        user.setUsername("testuser");
//        user.setUserInfo(new UserInfoEntity());
//
//        project = new ProjectEntity();
//        project.setId(101);
//        project.setCode("PROJ");
//        project.setName("Test Project");
//
//        parentTask = TaskEntity.builder()
//                .id(1001)
//                .projects(project)
//                .title("Parent Task")
//                .taskKey(1)
//                .status(TaskEnum.Status.ASSIGNED.getCode())
//                .isDeleted(false)
//                .userTasks(new HashSet<>())
//                .history(CommonUtils.MAPPER.createArrayNode())
//                .version(1)
//                .build();
//    }
//
//    @Nested
//    @DisplayName("Phương thức getTaskDetail")
//    class GetTaskDetailTests {
//
//        @Test
//        @DisplayName("Thành công khi lấy chi tiết task")
//        void getTaskDetail_Success() {
//            // Arrange
//            UserTaskEntity userTask = new UserTaskEntity(1, user, parentTask, UserTaskEnum.ASSIGNEE.getCode());
//            when(taskRepository.findById(parentTask.getId())).thenReturn(Optional.of(parentTask));
//            when(userTaskRepository.findByTasks_Id(parentTask.getId())).thenReturn(List.of(userTask));
//            when(taskRepository.countByParentIdAndIsDeletedFalse(parentTask.getId())).thenReturn(1L);
//
//            // Act
//            TaskDTO.TaskDetailDTO detail = taskService.getTaskDetail(parentTask.getId());
//
//            // Assert
//            assertNotNull(detail);
//            assertEquals(parentTask.getTitle(), detail.getTitle());
//            assertEquals(1, detail.getRelatedUsers().size());
//            assertEquals(user.getUsername(), detail.getRelatedUsers().get(0).getUsername());
//        }
//
//        @Test
//        @DisplayName("Thất bại khi không tìm thấy Task ID")
//        void getTaskDetail_ThrowsException_WhenNotFound() {
//            when(taskRepository.findById(999)).thenReturn(Optional.empty());
//            assertThrows(APIException.class, () -> taskService.getTaskDetail(999));
//        }
//    }
//
//    @Nested
//    @DisplayName("Phương thức createTask")
//    class CreateTaskTests {
//
//        @Test
//        @DisplayName("Thành công khi tạo task gốc (không có parent)")
//        void createTask_Success_RootTask() {
//            try (MockedStatic<CommonUtils> mockedUtils = mockStatic(CommonUtils.class)) {
//                // Arrange
//                mockedUtils.when(CommonUtils::getCurrentUserName).thenReturn("creator");
//                TaskDTO.CreateTaskRequest request = new TaskDTO.CreateTaskRequest(
//                        LocalDate.now(), null, project.getId(), "New Root Task", "Content",
//                        null, null, LocalDate.now().plusDays(5),
//                        List.of(user.getId()), List.of(user.getId()), List.of(user.getId()), List.of(user.getId()), "Desc"
//                );
//                when(projectRepository.findById(project.getId())).thenReturn(Optional.of(project));
//                when(userRepository.findAllById(any())).thenReturn(List.of(user));
//                when(taskRepository.findTopByProjectsIdOrderByTaskKeyDesc(project.getId())).thenReturn(Optional.of(parentTask));
//
//                // Giả lập việc save trả về một task đã có ID để getTaskDetail hoạt động
//                TaskEntity savedTask = new TaskEntity();
//                savedTask.setId(1002);
//                savedTask.setProjects(project);
//                when(taskRepository.save(any(TaskEntity.class))).thenReturn(savedTask);
//
//                // Mock dependencies cho getTaskDetail
//                when(taskRepository.findById(savedTask.getId())).thenReturn(Optional.of(savedTask));
//                when(userTaskRepository.findByTasks_Id(savedTask.getId())).thenReturn(Collections.emptyList());
//
//                // Act
//                TaskDTO.TaskDetailDTO result = taskService.createTask(request);
//
//                // Assert
//                assertNotNull(result);
//                ArgumentCaptor<TaskEntity> captor = ArgumentCaptor.forClass(TaskEntity.class);
//                verify(taskRepository).save(captor.capture());
//                TaskEntity taskToSave = captor.getValue();
//
//                assertNull(taskToSave.getParent());
//                assertEquals(1, taskToSave.getHeading());
//                assertEquals(2, taskToSave.getTaskKey()); // 1 (existing) + 1
//                assertEquals(4, taskToSave.getUserTasks().size());
//            }
//        }
//    }
//
//    @Nested
//    @DisplayName("Phương thức updateTaskStatus")
//    class UpdateTaskStatusTests {
//
//        @Test
//        @DisplayName("Kích hoạt luồng phê duyệt khi trạng thái là COMPLETED")
//        void updateTaskStatus_TriggersApproval_ForCompletedStatus() {
//            // Arrange
//            TaskDTO.UpdateTaskStatusRequest request = new TaskDTO.UpdateTaskStatusRequest(TaskEnum.Status.COMPLETED.getCode());
//            UserEntity approver = new UserEntity();
//            approver.setId(2);
//            parentTask.getUserTasks().add(new UserTaskEntity(1, approver, parentTask, UserTaskEnum.APPROVER.getCode()));
//
//            when(taskRepository.findByIdWithDetails(parentTask.getId())).thenReturn(Optional.of(parentTask));
//            when(approvalRequestRepository.save(any(ApprovalRequestEntity.class))).thenReturn(new ApprovalRequestEntity());
//
//            // Act & Assert
//            assertThrows(ApprovalPendingException.class, () -> taskService.updateTaskStatus(parentTask.getId(), request));
//
//            assertEquals(TaskEnum.RequestStatus.PENDING.getCode(), parentTask.getRequestStatus());
//            verify(approvalRequestRepository).save(any(ApprovalRequestEntity.class));
//            verify(applicationEventPublisher, times(2)).publishEvent(any());
//        }
//
//        @Test
//        @DisplayName("Cập nhật trực tiếp khi trạng thái không phải COMPLETED")
//        void updateTaskStatus_UpdatesDirectly_ForNonCompletedStatus() {
//            // Arrange
//            try (MockedStatic<CommonUtils> mockedUtils = mockStatic(CommonUtils.class)) {
//                mockedUtils.when(CommonUtils::getCurrentUserName).thenReturn("admin");
//                TaskDTO.UpdateTaskStatusRequest request = new TaskDTO.UpdateTaskStatusRequest(TaskEnum.Status.IN_PROGRESS.getCode());
//                when(taskRepository.findByIdWithDetails(parentTask.getId())).thenReturn(Optional.of(parentTask));
//                when(taskRepository.save(any(TaskEntity.class))).thenReturn(parentTask);
//
//                // Act
//                taskService.updateTaskStatus(parentTask.getId(), request);
//
//                // Assert
//                ArgumentCaptor<TaskEntity> captor = ArgumentCaptor.forClass(TaskEntity.class);
//                verify(taskRepository, times(1)).save(captor.capture());
//                TaskEntity updatedTask = captor.getValue();
//
//                assertEquals(TaskEnum.Status.IN_PROGRESS.getCode(), updatedTask.getStatus());
//            }
//        }
//
//        @Test
//        @DisplayName("Thất bại khi yêu cầu hoàn thành task đã hoàn thành")
//        void updateTaskStatus_ThrowsException_WhenAlreadyCompleted() {
//            parentTask.setStatus(TaskEnum.Status.COMPLETED.getCode());
//            TaskDTO.UpdateTaskStatusRequest request = new TaskDTO.UpdateTaskStatusRequest(TaskEnum.Status.COMPLETED.getCode());
//            when(taskRepository.findByIdWithDetails(parentTask.getId())).thenReturn(Optional.of(parentTask));
//
//            assertThrows(APIException.class, () -> taskService.updateTaskStatus(parentTask.getId(), request));
//        }
//
//        @Test
//        @DisplayName("Thất bại khi yêu cầu hoàn thành task đang chờ duyệt")
//        void updateTaskStatus_ThrowsException_WhenAlreadyPending() {
//            parentTask.setRequestStatus(TaskEnum.RequestStatus.PENDING.getCode());
//            TaskDTO.UpdateTaskStatusRequest request = new TaskDTO.UpdateTaskStatusRequest(TaskEnum.Status.COMPLETED.getCode());
//            when(taskRepository.findByIdWithDetails(parentTask.getId())).thenReturn(Optional.of(parentTask));
//
//            assertThrows(APIException.class, () -> taskService.updateTaskStatus(parentTask.getId(), request));
//        }
//    }
//
//    @Nested
//    @DisplayName("Lắng nghe sự kiện phê duyệt")
//    class ApprovalEventListeners {
//
//        @Test
//        @DisplayName("handleTaskCompletionApproval - Cập nhật task thành công khi được duyệt")
//        void handleTaskCompletionApproval_Success() {
//            // Arrange
//            ApprovalRequestEntity request = new ApprovalRequestEntity();
//            request.setRequestType("TASK");
//            request.setPayload(CommonUtils.MAPPER.createObjectNode().put("taskId", parentTask.getId()).put("finalStatus", TaskEnum.Status.COMPLETED.getCode()));
//
//            ApprovalExecutedEvent event = new ApprovalExecutedEvent(this, request);
//
//            when(taskRepository.findByIdWithDetails(parentTask.getId())).thenReturn(Optional.of(parentTask));
//            when(taskRepository.save(any(TaskEntity.class))).thenAnswer(inv -> inv.getArgument(0));
//
//            // Act
//            taskService.handleTaskCompletionApproval(event);
//
//            // Assert
//            ArgumentCaptor<TaskEntity> captor = ArgumentCaptor.forClass(TaskEntity.class);
//            verify(taskRepository, times(2)).save(captor.capture());
//
//            assertEquals(TaskEnum.Status.COMPLETED.getCode(), captor.getValue().getStatus());
//            assertEquals(TaskEnum.RequestStatus.APPROVED.getCode(), captor.getValue().getRequestStatus());
//        }
//
//        @Test
//        @DisplayName("handleTaskCompletionRejection - Cập nhật task thành công khi bị từ chối")
//        void handleTaskCompletionRejection_Success() {
//            // Arrange
//            ApprovalRequestEntity request = new ApprovalRequestEntity();
//            request.setRequestType("TASK");
//            request.setPayload(CommonUtils.MAPPER.createObjectNode().put("taskId", parentTask.getId()));
//
//            ApprovalRejectedEvent event = new ApprovalRejectedEvent(this, request);
//
//            when(taskRepository.findByIdWithDetails(parentTask.getId())).thenReturn(Optional.of(parentTask));
//            when(taskRepository.save(any(TaskEntity.class))).thenAnswer(inv -> inv.getArgument(0));
//
//            // Act
//            taskService.handleTaskCompletionRejection(event);
//
//            // Assert
//            ArgumentCaptor<TaskEntity> captor = ArgumentCaptor.forClass(TaskEntity.class);
//            verify(taskRepository, times(2)).save(captor.capture());
//            assertEquals(TaskEnum.RequestStatus.REJECTED.getCode(), captor.getValue().getRequestStatus());
//        }
//
//        @Test
//        @DisplayName("Lắng nghe sự kiện sẽ bỏ qua nếu không phải là loại 'TASK'")
//        void eventListeners_IgnoreNonTaskEvents() {
//            // Arrange
//            ApprovalRequestEntity request = new ApprovalRequestEntity();
//            request.setRequestType("PROJECT"); // Not a TASK
//            ApprovalExecutedEvent executedEvent = new ApprovalExecutedEvent(this, request);
//            ApprovalRejectedEvent rejectedEvent = new ApprovalRejectedEvent(this, request);
//
//            // Act
//            taskService.handleTaskCompletionApproval(executedEvent);
//            taskService.handleTaskCompletionRejection(rejectedEvent);
//
//            // Assert
//            verify(taskRepository, never()).findByIdWithDetails(anyInt());
//        }
//    }
//}