package com.chp.chpers.service.impl;

import com.google.auth.oauth2.ServiceAccountCredentials;
import com.google.cloud.storage.*;

import com.chp.chpers.common.constant.ErrorEnum;
import com.chp.chpers.common.exception.APIException;
import com.chp.chpers.config.GCS.GCSConfig;
import com.chp.chpers.service.StorageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class StorageServiceImpl implements StorageService {

    private final Storage storage;
    private final GCSConfig gcsConfig;

    @Override
    public String uploadFile(String folder, Boolean isSecret, MultipartFile file) {
        try {
            String fileName = generateFileName(folder, file.getOriginalFilename());
            BlobId blobId = BlobId.of(gcsConfig.getBucketName(), fileName);
            BlobInfo blobInfo = BlobInfo.newBuilder(blobId)
                    .setContentType(file.getContentType())
                    .build();

            // Upload file to GCS
            Blob blob = storage.create(blobInfo, file.getBytes());

            if (isSecret) {
                return fileName; // Trả về tên file để sau này tạo signed URL
            } else {
                return blob.getMediaLink(); // Trả về public URL
            }
        } catch (IOException e) {
            log.error("Error uploading file to GCS: {}", e.getMessage());
            throw new APIException(ErrorEnum.STORAGE_ERROR, "Không thể upload được file");
        }
    }

    @Override
    public byte[] downloadFile(String fileName) {
        try {
            Blob blob = storage.get(BlobId.of(gcsConfig.getBucketName(), fileName));
            return blob.getContent();
        } catch (StorageException e) {
            log.error("Error downloading file from GCS: {}", e.getMessage());
            throw new APIException(ErrorEnum.STORAGE_ERROR, "Không thể tải file");
        }
    }

    @Override
    public String generateSignedUrl(String fileName) throws IOException {
        BlobId blobId = BlobId.of(gcsConfig.getBucketName(), fileName);
        BlobInfo blobInfo = BlobInfo.newBuilder(blobId).build();

        return storage.signUrl(blobInfo, 15, TimeUnit.MINUTES,
                        Storage.SignUrlOption.signWith(ServiceAccountCredentials.fromStream(
                                new FileInputStream(gcsConfig.getCredentialsPath())
                        )))
                .toString();
    }

    private String generateFileName(String folder, String originalFileName) {
        return folder + "/" + UUID.randomUUID() + "_" + originalFileName;
    }
}