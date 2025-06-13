package com.chp.chpers.service.impl;

import com.chp.chpers.dto.FileDTO;
import com.chp.chpers.repository.CertificateRepository;
import com.chp.chpers.service.AsyncFileService;
import com.chp.chpers.service.FileService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile; // Cần import này để dùng trong một hàm helper mới

import java.io.IOException;

@Service
@RequiredArgsConstructor
@Slf4j
public class AsyncFileServiceImpl implements AsyncFileService {

    private final FileService fileService;
    private final CertificateRepository certificateRepo;

    @Override
    @Async
    @Transactional
    public void uploadCertificateFile(byte[] fileContent, String originalFilename, String contentType, Integer certificateId, Integer userId) {
        log.info("BACKGROUND JOB: Starting upload for certificateId: {}", certificateId);
        try {
            String destinationPath = "users/" + userId + "/certificates";

            // Tạo một đối tượng MultipartFile "giả" từ mảng byte để tương thích với FileService
            MultipartFile multipartFile = new ByteArrayMultipartFile(fileContent, originalFilename, originalFilename, contentType);

            FileDTO.FileResponse driveResponse = fileService.uploadFile(multipartFile, destinationPath);

            certificateRepo.findById(certificateId).ifPresent(cert -> {
                cert.setFileUrl(driveResponse.url());
                certificateRepo.save(cert);
                log.info("BACKGROUND JOB: Successfully updated certificateId {} with fileUrl.", certificateId);
            });

        } catch (Exception e) {
            log.error("BACKGROUND JOB: Upload FAILED for certificateId: {}. Error: {}", certificateId, e.getMessage(), e);
        }
    }
}

// Thêm class helper này vào cuối file hoặc tạo file mới
class ByteArrayMultipartFile implements MultipartFile {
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
    // Implement các phương thức của MultipartFile
    @Override public String getName() { return name; }
    @Override public String getOriginalFilename() { return originalFilename; }
    @Override public String getContentType() { return contentType; }
    @Override public boolean isEmpty() { return content == null || content.length == 0; }
    @Override public long getSize() { return content.length; }
    @Override public byte[] getBytes() throws IOException { return content; }
    @Override public java.io.InputStream getInputStream() throws IOException { return new java.io.ByteArrayInputStream(content); }
    @Override public void transferTo(java.io.File dest) throws IOException, IllegalStateException { new java.io.FileOutputStream(dest).write(content); }
}