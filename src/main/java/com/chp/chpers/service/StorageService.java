package com.chp.chpers.service;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.FileNotFoundException;
import java.io.IOException;

@Service
public interface StorageService {

    String uploadFile(String folder, Boolean isSecret, MultipartFile file);
    byte[] downloadFile(String fileName);
    String generateSignedUrl(String fileName) throws IOException;

}
