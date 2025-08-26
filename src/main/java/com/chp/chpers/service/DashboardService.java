package com.chp.chpers.service;

import com.chp.chpers.dto.DashboardDTO;

public interface DashboardService {

    /**
     * Lấy cấu hình layout dashboard cho người dùng hiện tại.
     * @return DTO chứa danh sách các component key.
     */
    DashboardDTO.DashboardLayout getDashboardLayout();

    /**
     * Lấy dữ liệu cho widget "Tổng quan của tôi".
     * @return DTO chứa các số liệu tổng hợp.
     */
    DashboardDTO.MySummaryWidget getMySummaryWidget();

    /**
     * Lấy dữ liệu cho biểu đồ trạng thái công việc của người dùng hiện tại.
     * @return DTO chứa dữ liệu biểu đồ.
     */
    DashboardDTO.TaskStatusChartWidget getTaskStatusChartWidget();

    /**
     * Lấy dữ liệu cho widget tiến độ các dự án người dùng đang tham gia.
     * @return DTO chứa danh sách tiến độ dự án.
     */
    DashboardDTO.ProjectProgressWidget getProjectProgressWidget();

}