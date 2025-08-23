package com.chp.chpers.service.impl;

import com.chp.chpers.dto.FileDTO;
import com.chp.chpers.service.FileService;
import com.google.api.client.googleapis.javanet.GoogleNetHttpTransport;
import com.google.api.client.http.FileContent;
import com.google.api.client.http.HttpRequestInitializer;
import com.google.api.client.http.HttpTransport;
import com.google.api.client.json.JsonFactory;
import com.google.api.client.json.gson.GsonFactory;
import com.google.api.services.drive.Drive;
import com.google.api.services.drive.DriveScopes;
import com.google.api.services.drive.model.File;
import com.google.api.services.drive.model.FileList;
import com.google.api.services.drive.model.Permission; // <-- THÊM IMPORT NÀY
import com.google.auth.http.HttpCredentialsAdapter;
import com.google.auth.oauth2.GoogleCredentials;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.security.GeneralSecurityException;
import java.util.Base64;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

@Service
@Slf4j
public class GoogleDriveFileServiceImpl implements FileService {

    @Value("${gdrive.application.name}")
    private String applicationName;

    @Value("${gdrive.service-account.credentials-path:#{null}}")
    private Resource credentialsResource;

    @Value("${gdrive.shared-drive.id}")
    private String sharedDriveId;

    private static final JsonFactory JSON_FACTORY = GsonFactory.getDefaultInstance();

    private Drive getDriveService() throws IOException, GeneralSecurityException {
        HttpTransport httpTransport = GoogleNetHttpTransport.newTrustedTransport();
        GoogleCredentials credentials;

        // Lấy chuỗi credentials ĐÃ ĐƯỢC MÃ HÓA BASE64 từ biến môi trường
        String encodedCredentials = System.getenv("GDRIVE_CREDENTIALS_JSON");

        if (encodedCredentials != null && !encodedCredentials.isEmpty()) {
            // Chạy trên môi trường PROD (Cloud Run)
            log.info("Found 'GDRIVE_CREDENTIALS_JSON' env var. Decoding from Base64...");

            // BƯỚC QUAN TRỌNG: GIẢI MÃ BASE64 TRƯỚC
            byte[] decodedBytes = Base64.getDecoder().decode(encodedCredentials);

            // Tạo InputStream từ chuỗi đã được giải mã
            InputStream credentialsStream = new ByteArrayInputStream(decodedBytes);
            credentials = GoogleCredentials.fromStream(credentialsStream)
                    .createScoped(Collections.singleton(DriveScopes.DRIVE));

        } else if (credentialsResource != null && credentialsResource.exists()) {
            // Chạy trên môi trường DEV, đọc từ file path (không cần Base64)
            log.info("Loading Google Drive credentials from resource file: {}", credentialsResource.getFilename());
            credentials = GoogleCredentials.fromStream(credentialsResource.getInputStream())
                    .createScoped(Collections.singleton(DriveScopes.DRIVE));

        } else {
            // Trường hợp dự phòng hoặc không tìm thấy credentials
            throw new IOException("Google Drive credentials not found. Please set either GDRIVE_CREDENTIALS_JSON env var or gdrive.service-account.credentials-path property.");
        }

        final HttpCredentialsAdapter credentialsAdapter = new HttpCredentialsAdapter(credentials);
        final int timeoutMinutes = 1;
        final int timeoutMilliseconds = timeoutMinutes * 60 * 1000;

        HttpRequestInitializer requestInitializer = request -> {
            // 1. Áp dụng credentials vào request
            credentialsAdapter.initialize(request);
            // 2. Thiết lập thời gian chờ (timeout)
            request.setConnectTimeout(timeoutMilliseconds); // Thời gian chờ để kết nối
            request.setReadTimeout(timeoutMilliseconds);    // Thời gian chờ để đọc dữ liệu
        };


        return new Drive.Builder(httpTransport, JSON_FACTORY, requestInitializer) // <-- SỬ DỤNG requestInitializer ĐÃ CẤU HÌNH
                .setApplicationName(applicationName)
                .build();
    }


    private String getOrCreateFolder(String path, Drive drive) throws IOException {
        String parentId = getChpErsRootFolderId(drive);
        String[] folderNames = path.split("/");

        for (String name : folderNames) {
            if (name == null || name.trim().isEmpty()) continue;

            String query = "mimeType='application/vnd.google-apps.folder' and name='" + name + "' and '" + parentId + "' in parents and trashed=false";
            FileList result = drive.files().list()
                    .setQ(query)
                    .setCorpora("drive")
                    .setDriveId(sharedDriveId)
                    .setIncludeItemsFromAllDrives(true)
                    .setSupportsAllDrives(true)
                    .setFields("files(id)")
                    .execute();

            if (result.getFiles().isEmpty()) {
                File folder = new File();
                folder.setName(name);
                folder.setMimeType("application/vnd.google-apps.folder");
                folder.setParents(Collections.singletonList(parentId));
                File createdFolder = drive.files().create(folder).setSupportsAllDrives(true).execute();
                parentId = createdFolder.getId();
                log.info("Created folder '{}' with ID: {}", name, parentId);
            } else {
                parentId = result.getFiles().get(0).getId();
            }
        }
        return parentId;
    }

    private String getChpErsRootFolderId(Drive drive) throws IOException {
        final String rootFolderName = "CHP-ERS";
        String query = "mimeType='application/vnd.google-apps.folder' and name='" + rootFolderName + "' and '" + sharedDriveId + "' in parents and trashed=false";

        FileList result = drive.files().list()
                .setQ(query)
                .setCorpora("drive")
                .setDriveId(sharedDriveId)
                .setIncludeItemsFromAllDrives(true)
                .setSupportsAllDrives(true)
                .setFields("files(id)")
                .execute();

        if (result.getFiles().isEmpty()) {
            log.info("Root folder '{}' not found in Shared Drive. Creating it...", rootFolderName);
            File folder = new File();
            folder.setName(rootFolderName);
            folder.setMimeType("application/vnd.google-apps.folder");
            folder.setParents(Collections.singletonList(sharedDriveId));
            File createdFolder = drive.files().create(folder).setSupportsAllDrives(true).execute();
            log.info("Created root folder '{}' with ID: {}", rootFolderName, createdFolder.getId());
            return createdFolder.getId();
        } else {
            return result.getFiles().get(0).getId();
        }
    }

    @Override
    public FileDTO.FileResponse uploadFile(MultipartFile multipartFile, String destinationPath) throws IOException, GeneralSecurityException {
        Drive drive = getDriveService();
        String folderId = getOrCreateFolder(destinationPath, drive);

        File fileMetadata = new File();
        fileMetadata.setName(multipartFile.getOriginalFilename());
        fileMetadata.setParents(Collections.singletonList(folderId));

        java.io.File tempFile = java.io.File.createTempFile("upload-", multipartFile.getOriginalFilename());
        multipartFile.transferTo(tempFile);
        FileContent mediaContent = new FileContent(multipartFile.getContentType(), tempFile);

        try {
            // Bước 1: Upload file lên Drive như bình thường
            File uploadedFile = drive.files().create(fileMetadata, mediaContent)
                    .setSupportsAllDrives(true)
                    .setFields("id, name, webViewLink, size") // Lấy webViewLink để dùng cho file không phải ảnh
                    .execute();
            log.info("Uploaded file '{}' with ID: {}", uploadedFile.getName(), uploadedFile.getId());

            String finalUrl;

            // Bước 2: Kiểm tra nếu là file ảnh thì public và tạo link trực tiếp
            if (isImage(multipartFile)) {
                log.info("File is an image. Making it public and generating direct view link.");
                // 2a. Set quyền công khai
                makeFilePublic(drive, uploadedFile.getId());
                // 2b. Tạo URL xem trực tiếp
                finalUrl = "https://drive.google.com/uc?export=view&id=" + uploadedFile.getId();
            } else {
                // Nếu không phải ảnh, giữ nguyên link private
                log.info("File is not an image. Using private webViewLink.");
                finalUrl = uploadedFile.getWebViewLink();
            }

            // Bước 3: Trả về DTO với URL đã được xử lý
            return new FileDTO.FileResponse(
                    uploadedFile.getId(),
                    uploadedFile.getName(),
                    finalUrl,
                    uploadedFile.getSize()
            );

        } finally {
            tempFile.delete();
        }
    }

    private boolean isImage(MultipartFile file) {
        String contentType = file.getContentType();
        return contentType != null && contentType.startsWith("image/");
    }

    private void makeFilePublic(Drive drive, String fileId) throws IOException {
        Permission filePermission = new Permission()
                .setType("anyone")
                .setRole("reader");

        drive.permissions().create(fileId, filePermission)
                .setSupportsAllDrives(true) // Cần thiết khi làm việc với Shared Drive
                .execute();
        log.info("Successfully made file public with ID: {}", fileId);
    }

}