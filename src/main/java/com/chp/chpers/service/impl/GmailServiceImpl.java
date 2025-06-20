package com.chp.chpers.service.impl;

import com.chp.chpers.service.EmailService;
import com.google.api.client.googleapis.javanet.GoogleNetHttpTransport;
import com.google.api.client.http.HttpTransport;
import com.google.api.client.json.JsonFactory;
import com.google.api.client.json.gson.GsonFactory;
import com.google.api.services.gmail.Gmail;
import com.google.api.services.gmail.GmailScopes;
import com.google.api.services.gmail.model.Message;
import com.google.auth.http.HttpCredentialsAdapter;
import com.google.auth.oauth2.GoogleCredentials;
import jakarta.mail.MessagingException;
import jakarta.mail.Session;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Base64;
import java.util.Collections;
import java.util.Properties;

@Service
@Slf4j
public class GmailServiceImpl implements EmailService {

    private static final JsonFactory JSON_FACTORY = GsonFactory.getDefaultInstance();
    private static final String USER_ID = "me"; // 'me' chỉ đến chính tài khoản service account

    @Value("${gdrive.application.name}")
    private String applicationName;

    @Value("${chp.ers.mail.sender}")
    private String senderEmail;

    @Value("${gdrive.service-account.credentials-path:#{null}}")
    private Resource credentialsResource;

    /**
     * Lấy đối tượng service đã được xác thực của Gmail.
     * Logic này tương tự như GoogleDriveFileServiceImpl.
     */
    private Gmail getGmailService() throws Exception {
        HttpTransport httpTransport = GoogleNetHttpTransport.newTrustedTransport();
        GoogleCredentials credentials = getCredentials();

        return new Gmail.Builder(httpTransport, JSON_FACTORY, new HttpCredentialsAdapter(credentials))
                .setApplicationName(applicationName)
                .build();
    }

    /**
     * Lấy credentials từ biến môi trường (prod) hoặc từ file (dev).
     */
    private GoogleCredentials getCredentials() throws IOException {
        String encodedCredentials = System.getenv("GDRIVE_CREDENTIALS_JSON");

        GoogleCredentials credentials; // Khai báo credentials ở ngoài

        if (encodedCredentials != null && !encodedCredentials.isEmpty()) {
            log.info("Found 'GDRIVE_CREDENTIALS_JSON' env var for email service. Decoding from Base64...");
            byte[] decodedBytes = Base64.getDecoder().decode(encodedCredentials);
            try (InputStream credentialsStream = new ByteArrayInputStream(decodedBytes)) {
                credentials = GoogleCredentials.fromStream(credentialsStream); // Tải credentials
            }
        } else if (credentialsResource != null && credentialsResource.exists()) {
            log.info("Loading email service credentials from resource file: {}", credentialsResource.getFilename());
            try (InputStream credentialsStream = credentialsResource.getInputStream()) {
                credentials = GoogleCredentials.fromStream(credentialsStream); // Tải credentials
            }
        } else {
            throw new IOException("Email service credentials not found. Please set GDRIVE_CREDENTIALS_JSON or gdrive.service-account.credentials-path.");
        }

        // THÊM ĐOẠN SAU VÀO CUỐI PHƯƠNG THỨC
        // Chỉ định user để mạo danh (impersonate) và các quyền (scopes) cần thiết
        return credentials.createScoped(Collections.singleton(GmailScopes.GMAIL_SEND))
                .createDelegated(senderEmail); // Quan trọng nhất!
    }

    /**
     * Tạo một đối tượng MimeMessage từ các thông tin email.
     */
    private Message createEmailMessage(String to, String subject, String htmlContent) throws MessagingException, IOException {
        Properties props = new Properties();
        Session session = Session.getDefaultInstance(props, null);
        MimeMessage mimeMessage = new MimeMessage(session);

        mimeMessage.setFrom(new InternetAddress(senderEmail));
        mimeMessage.addRecipient(MimeMessage.RecipientType.TO, new InternetAddress(to));
        mimeMessage.setSubject(subject, "UTF-8");
        mimeMessage.setContent(htmlContent, "text/html; charset=utf-8");

        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        mimeMessage.writeTo(buffer);
        byte[] rawMessageBytes = buffer.toByteArray();
        String encodedEmail = Base64.getUrlEncoder().encodeToString(rawMessageBytes);

        Message message = new Message();
        message.setRaw(encodedEmail);
        return message;
    }

    @Override
    @Async
    public void sendEmail(String to, String subject, String htmlContent) {
        if (to == null || to.isBlank()) {
            log.warn("Attempted to send email to an empty address. Subject: {}", subject);
            return;
        }

        try {
            log.info("Attempting to send email to: {}", to);
            Gmail service = getGmailService();
            Message emailMessage = createEmailMessage(to, subject, htmlContent);

            service.users().messages().send(USER_ID, emailMessage).execute();
            log.info("Email sent successfully to: {}", to);
        } catch (Exception e) {
            log.error("Failed to send email to {}. Subject: '{}'. Error: {}", to, subject, e.getMessage(), e);
        }
    }
}