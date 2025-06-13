package com.chp.chpers.service;

import org.springframework.scheduling.annotation.Async;

public interface AsyncFileService {

    /**
     * Tải file chứng chỉ lên Drive và cập nhật lại URL cho CertificateEntity.
     * @param fileContent Nội dung file dưới dạng mảng byte.
     * @param originalFilename Tên file gốc.
     * @param contentType Kiểu nội dung của file (MIME type).
     * @param certificateId ID của CertificateEntity đã được lưu.
     * @param userId ID của người dùng để tạo đường dẫn thư mục logic.
     */
    @Async
    void uploadCertificateFile(byte[] fileContent, String originalFilename, String contentType, Integer certificateId, Integer userId);
}