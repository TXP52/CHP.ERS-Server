package com.chp.chpers.service.impl;

import com.chp.chpers.common.constant.ApprovalStatusEnum;
import com.chp.chpers.common.constant.ProjectStatusEnum;
import com.chp.chpers.common.constant.TaskEnum;
import com.chp.chpers.config.cache.UserContextCacheService;
import com.chp.chpers.dto.DashboardDTO;
import com.chp.chpers.dto.UserContextDTO;
import com.chp.chpers.entity.ProjectPermissionEntity;
import com.chp.chpers.repository.ApprovalRequestRepository;
import com.chp.chpers.repository.ProjectPermissionRepository;
import com.chp.chpers.repository.TaskRepository;
import com.chp.chpers.repository.UserRepository;
import com.chp.chpers.service.DashboardService;
import com.chp.chpers.service.NotificationService;
import com.chp.chpers.util.CommonUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class DashboardServiceImpl implements DashboardService {

    private final UserContextCacheService userContextCacheService;
    private final UserRepository userRepository;
    private final TaskRepository taskRepository;
    private final ApprovalRequestRepository approvalRepository;
    private final NotificationService notificationService;
    private final ProjectPermissionRepository projectPermissionRepository;


    @Override
    public DashboardDTO.DashboardLayout getDashboardLayout() {
        Integer currentUserId = CommonUtils.getCurrentUserId();
        UserContextDTO context = userContextCacheService.getUserContext(currentUserId);

        List<String> components = new ArrayList<>();
        components.add("my_summary");
        components.add("pending_approvals");
        components.add("task_status_chart");
        components.add("project_progress");

        return DashboardDTO.DashboardLayout.builder()
                .components(components)
                .build();
    }

    @Override
    public DashboardDTO.MySummaryWidget getMySummaryWidget() {
        Integer currentUserId = CommonUtils.getCurrentUserId();

        // 1. Đếm công việc đang hoạt động
        List<Integer> activeTaskStatuses = List.of(
                TaskEnum.Status.ASSIGNED.getCode(),
                TaskEnum.Status.IN_PROGRESS.getCode(),
                TaskEnum.Status.BEHIND_SCHEDULE.getCode()
        );
        long activeTasks = taskRepository.countTasksForUserByStatuses(currentUserId, activeTaskStatuses);

        // 2. Đếm yêu cầu phê duyệt do mình gửi đang chờ
        long myPendingRequests = approvalRepository.countMyRequestsByProjectAndStatusNative(
                currentUserId, null, ApprovalStatusEnum.PENDING.getCode()
        );

        // 3. Đếm thông báo chưa đọc
        long unreadNotifications = notificationService.countUnreadNotifications(currentUserId);

        // 4. Đếm các mục hồ sơ chưa xác minh
        Object[] unverifiedCountsArray = (Object[]) userRepository.countAllUnverifiedEntitiesByUserId(currentUserId)[0];
        long unverifiedItems = 0;
        if (unverifiedCountsArray != null) {
            unverifiedItems = ((Number) unverifiedCountsArray[0]).longValue() +
                    ((Number) unverifiedCountsArray[1]).longValue() +
                    ((Number) unverifiedCountsArray[2]).longValue() +
                    ((Number) unverifiedCountsArray[3]).longValue();
        }


        return DashboardDTO.MySummaryWidget.builder()
                .activeTasks(activeTasks)
                .myPendingRequests(myPendingRequests)
                .unreadNotifications(unreadNotifications)
                .unverifiedItems(unverifiedItems)
                .build();
    }

    @Override
    public DashboardDTO.TaskStatusChartWidget getTaskStatusChartWidget() {
        Integer currentUserId = CommonUtils.getCurrentUserId();

        // Query để đếm số lượng task theo từng trạng thái
        List<Object[]> statusCounts = taskRepository.countTasksForUserByStatuses2(currentUserId, null);

        // Chuyển đổi kết quả query sang định dạng DTO cho biểu đồ
        List<DashboardDTO.ChartDataPoint> series = statusCounts.stream()
                .map(row -> DashboardDTO.ChartDataPoint.builder()
                        .label(TaskEnum.Status.getDescriptionByCode((Integer) row[0]))
                        .value(((Number) row[1]).longValue())
                        .build())
                .collect(Collectors.toList());

        return DashboardDTO.TaskStatusChartWidget.builder().series(series).build();
    }

    @Override
    public DashboardDTO.ProjectProgressWidget getProjectProgressWidget() {
        Integer currentUserId = CommonUtils.getCurrentUserId();

        List<ProjectPermissionEntity> permissions = projectPermissionRepository.findByUsers_IdAndIsDeletedFalse(currentUserId);

        List<DashboardDTO.ProjectProgressItem> projectItems = permissions.stream()
                .map(ProjectPermissionEntity::getProjects)
                .filter(project -> !Boolean.TRUE.equals(project.getIsDeleted())) // Chỉ lấy dự án đang hoạt động
                .map(project -> DashboardDTO.ProjectProgressItem.builder()
                        .projectId(project.getId())
                        .projectName(project.getName())
                        .projectCode(project.getCode())
                        .completionPercentage(project.getCompletionPercentage())
                        .status(ProjectStatusEnum.fromCode(project.getStatus()).getDescription())
                        .build())
                .collect(Collectors.toList());

        return DashboardDTO.ProjectProgressWidget.builder()
                .projects(projectItems)
                .build();
    }
}