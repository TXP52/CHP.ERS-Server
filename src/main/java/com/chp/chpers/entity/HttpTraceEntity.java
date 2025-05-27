package com.chp.chpers.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "http_traces")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class HttpTraceEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    private LocalDateTime timestamp;
    private String principal;
    private String session;
    
    @Column(name = "request_method")
    private String requestMethod;
    
    @Column(name = "request_uri")
    private String requestUri;
    
    @Column(name = "request_headers")
    private String requestHeaders;
    
    @Column(name = "response_status")
    private Integer responseStatus;
    
    @Column(name = "response_headers")
    private String responseHeaders;
    
    @Column(name = "ip_address")
    private String ipAddress;
    
    @Column(name = "response_time_ms")
    private Double responseTimeMs;
}