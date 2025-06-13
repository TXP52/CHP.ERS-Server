package com.chp.chpers.service;

import com.chp.chpers.dto.FileDTO;
import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;
import java.security.GeneralSecurityException;

public interface FileService {

    /**
     * Tải một file lên Google Drive tới một đường dẫn logic.
     * @param file File đầu vào.
     * @param destinationPath Đường dẫn thư mục logic, ví dụ: "users/123/certificates".
     * @return Thông tin của file đã được tải lên.
     * @throws IOException
     * @throws GeneralSecurityException
     */
    FileDTO.FileResponse uploadFile(MultipartFile file, String destinationPath) throws IOException, GeneralSecurityException;
}