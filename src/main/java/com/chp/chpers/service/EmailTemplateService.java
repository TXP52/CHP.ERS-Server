package com.chp.chpers.service;

import java.util.List;
import java.util.Map;

public interface EmailTemplateService {
    /**
     * Tạo nội dung HTML cho một email thông báo đơn giản.
     * @param title Tiêu đề chính trong email.
     * @param message Nội dung thông báo.
     * @param ctaLink URL của nút kêu gọi hành động (call-to-action).
     * @param ctaText Chữ hiển thị trên nút.
     * @return Chuỗi HTML hoàn chỉnh.
     */
    String generateNotificationHtml(String title, String message, String ctaLink, String ctaText);

    /**
     * Tạo nội dung HTML cho một email có chứa bảng dữ liệu.
     * @param title Tiêu đề chính trong email.
     * @param headers Danh sách các tiêu đề cột của bảng.
     * @param rows Danh sách các hàng, mỗi hàng là một danh sách các chuỗi.
     * @return Chuỗi HTML hoàn chỉnh.
     */
    String generateTableReportHtml(String title, List<String> headers, List<List<String>> rows);

    /**
     * Một phương thức tổng quát sử dụng Map để truyền dữ liệu động.
     * @param templateName Tên của file template (không bao gồm .html).
     * @param contextData Map chứa các biến và giá trị cần đưa vào template.
     * @return Chuỗi HTML hoàn chỉnh.
     */
    String generateHtmlFromTemplate(String templateName, Map<String, Object> contextData);
}