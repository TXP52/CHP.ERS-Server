package com.chp.chpers.service.impl;

import com.chp.chpers.dto.FileDTO;
import com.chp.chpers.service.AsyncFileService;
import com.chp.chpers.service.FileService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.function.BiConsumer;

@Service
@RequiredArgsConstructor
@Slf4j
public class AsyncFileServiceImpl implements AsyncFileService {

    private final FileService fileService;

    @Override
    @Async
    public <T> void uploadAndAssociateFile(
            byte[] fileContent,
            String originalFilename,
            String contentType,
            String destinationPath,
            T entityId,
            BiConsumer<T, String> idUrlConsumer) {

        if (fileContent == null || fileContent.length == 0) {
            log.warn("Attempted to upload an empty file for entityId: {}. Skipping.", entityId);
            return;
        }

        log.info("BACKGROUND JOB: Starting file upload for entityId: {}", entityId);
        try {
            // Tạo một đối tượng MultipartFile "an toàn" từ mảng byte trong bộ nhớ.
            // Đối tượng này có thể được truyền đi giữa các luồng mà không sợ mất file.
            MultipartFile multipartFile = new ByteArrayMultipartFile(fileContent, originalFilename, originalFilename, contentType);

            // Gọi FileService hiện có với đối tượng an toàn này
            FileDTO.FileResponse driveResponse = fileService.uploadFile(multipartFile, destinationPath);

            if (driveResponse != null && driveResponse.url() != null) {
                log.info("BACKGROUND JOB: File uploaded successfully for entityId: {}. URL: {}", entityId, driveResponse.url());
                idUrlConsumer.accept(entityId, driveResponse.url());
                log.info("BACKGROUND JOB: Successfully associated file with entityId {}", entityId);
            } else {
                log.error("BACKGROUND JOB: Upload for entityId: {} returned null or no URL.", entityId);
            }

        } catch (Exception e) {
            log.error("BACKGROUND JOB: Upload FAILED for entityId: {}. Error: {}", entityId, e.getMessage(), e);
        }
    }

    /**
     * Lớp nội bộ giúp tạo một đối tượng MultipartFile từ một mảng byte.
     * Điều này cho phép chúng ta truyền dữ liệu tệp một cách an toàn cho các tác vụ bất đồng bộ.
     */
    private static class ByteArrayMultipartFile implements MultipartFile {
        private final byte[] content;
        private final String name;
        private final String originalFilename;
        private final String contentType;

        public ByteArrayMultipartFile(byte[] content, String name, String originalFilename, String contentType) {
            this.content = content;
            this.name = name;
            this.originalFilename = originalFilename;
            this.contentType = contentType;
        }

        @Override
        public String getName() { return name; }

        @Override
        public String getOriginalFilename() { return originalFilename; }

        @Override
        public String getContentType() { return contentType; }

        @Override
        public boolean isEmpty() { return content == null || content.length == 0; }

        @Override
        public long getSize() { return content.length; }

        @Override
        public byte[] getBytes() throws IOException { return content; }

        @Override
        public InputStream getInputStream() throws IOException { return new ByteArrayInputStream(content); }

        @Override
        public void transferTo(File dest) throws IOException, IllegalStateException {
            try (FileOutputStream fos = new FileOutputStream(dest)) {
                fos.write(content);
            }
        }
    }
}
