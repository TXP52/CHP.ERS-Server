package com.chp.chpers.config.GCS;

import com.google.auth.Credentials;
import com.google.auth.oauth2.GoogleCredentials;
import com.google.cloud.http.HttpTransportOptions;
import com.google.cloud.storage.Storage;
import com.google.cloud.storage.StorageOptions;
import java.util.concurrent.TimeUnit;
import lombok.Getter;
import lombok.Setter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.io.IOException;

import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.threeten.bp.Duration;

@Configuration
@ConfigurationProperties(prefix = "gcs")
@Getter
@Setter
public class GCSConfig {

    @Value("${gcs.project-id}")
    private String projectId;
    @Value("${gcs.bucket-name}")
    private String bucketName;
    @Value("${gcs.credentials-path}")
    private String credentialsPath;

    @Bean
    public Storage storage() throws IOException {
        Resource resource = new ClassPathResource(credentialsPath.replace("classpath:", ""));
        GoogleCredentials credentials = GoogleCredentials
                .fromStream(resource.getInputStream());

        return StorageOptions.getDefaultInstance()
                .toBuilder()
                .setProjectId(projectId)
//                .setCredentials(credentials)
                .setTransportOptions(HttpTransportOptions.newBuilder()
                        .setConnectTimeout(60000)
                        .setReadTimeout(60000)
                        .build())
                .setRetrySettings(
                        StorageOptions.getDefaultRetrySettings().toBuilder()
                                .setMaxRetryDelay(Duration.ofSeconds(30))
                                .build()
                )
                .build()
                .getService();
    }
}
