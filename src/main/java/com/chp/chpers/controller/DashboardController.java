package com.chp.chpers.controller;

import com.chp.chpers.common.dto.APIResponse;
import com.chp.chpers.dto.DashboardDTO;
import com.chp.chpers.service.DashboardService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/dashboard")
@RequiredArgsConstructor
@Tag(name = "Dashboard", description = "APIs cung cấp dữ liệu cho Dashboard")
public class DashboardController {

    private final DashboardService dashboardService;

    @GetMapping("/layout")
    @Operation(summary = "Lấy cấu trúc layout (các widget) cho dashboard của người dùng hiện tại")
    public ResponseEntity<APIResponse<DashboardDTO.DashboardLayout>> getDashboardLayout() {
        DashboardDTO.DashboardLayout layout = dashboardService.getDashboardLayout();
        return APIResponse.build(layout);
    }

    @GetMapping("/widget/my-summary")
    @Operation(summary = "Lấy dữ liệu cho widget 'Tổng quan của tôi'")
    public ResponseEntity<APIResponse<DashboardDTO.MySummaryWidget>> getMySummaryWidget() {
        DashboardDTO.MySummaryWidget summary = dashboardService.getMySummaryWidget();
        return APIResponse.build(summary);
    }

    @GetMapping("/widget/task-status-chart")
    @Operation(summary = "Lấy dữ liệu cho biểu đồ tròn phân bổ công việc theo trạng thái")
    public ResponseEntity<APIResponse<DashboardDTO.TaskStatusChartWidget>> getTaskStatusChart() {
        DashboardDTO.TaskStatusChartWidget chartData = dashboardService.getTaskStatusChartWidget();
        return APIResponse.build(chartData);
    }

    @GetMapping("/widget/project-progress")
    @Operation(summary = "Lấy dữ liệu cho widget tiến độ các dự án đang tham gia")
    public ResponseEntity<APIResponse<DashboardDTO.ProjectProgressWidget>> getProjectProgress() {
        DashboardDTO.ProjectProgressWidget progressData = dashboardService.getProjectProgressWidget();
        return APIResponse.build(progressData);
    }
}