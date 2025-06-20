package com.chp.chpers.service;

import org.springframework.scheduling.annotation.Async;

public interface EmailService {
    /**
     * Gửi một email với nội dung HTML.
     * Phương thức này sẽ được thực thi bất đồng bộ.
     * @param to Địa chỉ email người nhận.
     * @param subject Tiêu đề email.
     * @param htmlContent Nội dung email dưới dạng chuỗi HTML.
     */
    @Async
    void sendEmail(String to, String subject, String htmlContent);
}