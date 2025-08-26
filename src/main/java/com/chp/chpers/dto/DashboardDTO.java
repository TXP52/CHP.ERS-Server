package com.chp.chpers.dto;

import lombok.Builder;

import java.util.List;

public class DashboardDTO {

    /**
     * DTO chứa cấu trúc layout của dashboard cho người dùng hiện tại.
     * @param components Danh sách các key định danh cho từng widget (ví dụ: "my_summary").
     */
    @Builder
    public record DashboardLayout(
            List<String> components
    ) {}

    /**
     * DTO chứa dữ liệu cho widget "Tổng quan của tôi".
     */
    @Builder
    public record MySummaryWidget(
            long activeTasks,
            long myPendingRequests,
            long unreadNotifications,
            long unverifiedItems
    ) {}

    /**
     * DTO cho một điểm dữ liệu trên biểu đồ (ví dụ: một lát cắt của biểu đồ tròn).
     */
    @Builder
    public record ChartDataPoint(
            String label, // Nhãn hiển thị (e.g., "Đang tiến hành")
            long value    // Giá trị tương ứng
    ) {}

    /**
     * DTO chứa dữ liệu cho widget biểu đồ phân bổ công việc.
     */
    @Builder
    public record TaskStatusChartWidget(
            List<ChartDataPoint> series
    ) {}

    /**
     * DTO cho một mục trong danh sách tiến độ dự án.
     */
    @Builder
    public record ProjectProgressItem(
            Integer projectId,
            String projectName,
            String projectCode,
            Integer completionPercentage,
            String status
    ) {}

    /**
     * DTO chứa dữ liệu cho widget tiến độ dự án.
     */
    @Builder
    public record ProjectProgressWidget(
            List<ProjectProgressItem> projects
    ) {}
}