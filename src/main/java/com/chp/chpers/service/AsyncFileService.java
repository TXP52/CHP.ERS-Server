package com.chp.chpers.service;

import org.springframework.scheduling.annotation.Async;
import org.springframework.web.multipart.MultipartFile;

import java.util.function.BiConsumer;

public interface AsyncFileService {

    /**
     * Tải tệp lên một cách bất đồng bộ và thực hiện một hành động để liên kết tệp với entity.
     * @param fileContent Nội dung tệp dưới dạng mảng byte.
     * @param originalFilename Tên file gốc.
     * @param contentType Kiểu nội dung của file (MIME type).
     * @param destinationPath Đường dẫn thư mục logic trên Drive (ví dụ: "users/123/certificates").
     * @param entityId ID của entity cần liên kết (kiểu generic).
     * @param idUrlConsumer Hành động (lambda) sẽ được thực thi sau khi tải tệp thành công.
     * Nó nhận vào entityId và fileUrl.
     * @param <T> Kiểu dữ liệu của entityId (ví dụ: Integer, Long).
     */
    @Async
    <T> void uploadAndAssociateFile(
            byte[] fileContent,
            String originalFilename,
            String contentType,
            String destinationPath,
            T entityId,
            BiConsumer<T, String> idUrlConsumer
    );
}
