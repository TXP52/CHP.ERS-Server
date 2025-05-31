package com.chp.chpers.common.util;

import com.chp.chpers.entity.UserInfoEntity;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.chp.chpers.common.exception.APIException;
import java.io.IOException;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Enumeration;
import java.util.UUID;

import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.MDC;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.HttpHeaders;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.multipart.MultipartFile;

@Slf4j
public class CommonUtil {

    private static final String LOCALHOST_IPV4 = "127.0.0.1";
    private static final String LOCALHOST_IPV6 = "0:0:0:0:0:0:0:1";
    private static final String UNKNOWN = "unknown";

    private CommonUtil() {
        throw new IllegalStateException("Utility class");
    }

    public static HttpServletRequest getCurrentHttpRequest() {
        RequestAttributes requestAttributes = RequestContextHolder.getRequestAttributes();
        if (requestAttributes instanceof ServletRequestAttributes requestAttr) {
            return requestAttr.getRequest();
        }
        log.info("Not called in the context of an HTTP request");
        return null;
    }

    public static String toJson(Object obj) {
        try {
            ObjectMapper objectMapper = new ObjectMapper();
            objectMapper.registerModule(new JavaTimeModule());
            objectMapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
            objectMapper.setPropertyNamingStrategy(PropertyNamingStrategies.SNAKE_CASE);
            return objectMapper.writeValueAsString(obj);
        } catch (JsonProcessingException e) {
            throw new APIException(e.getMessage());
        }
    }

    public static <T> T fromJson(String json, Class<T> returnType) {
        try {
            ObjectMapper objectMapper = new ObjectMapper();
            objectMapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
            objectMapper.setPropertyNamingStrategy(PropertyNamingStrategies.SNAKE_CASE);
            return objectMapper.readValue(json, returnType);
        } catch (JsonProcessingException e) {
            throw new APIException(e.getMessage());
        }
    }


    public static <T> T fromJson(String json, TypeReference<T> valueTypeRef) {
        try {
            return new ObjectMapper().readValue(json, valueTypeRef);
        } catch (JsonProcessingException e) {
            throw new APIException(e.getMessage());
        }
    }

    public static String generateRandomUUID() {
        return UUID.randomUUID().toString().replace("-", "");
    }

    public static String getClientIp(HttpServletRequest request) {
        String ipAddress = request.getHeader("X-Forwarded-For");

        if (StringUtils.isEmpty(ipAddress) || UNKNOWN.equalsIgnoreCase(ipAddress)) {
            ipAddress = request.getHeader("Proxy-Client-IP");
        }

        if (StringUtils.isEmpty(ipAddress) || UNKNOWN.equalsIgnoreCase(ipAddress)) {
            ipAddress = request.getHeader("WL-Proxy-Client-IP");
        }

        if (StringUtils.isEmpty(ipAddress) || UNKNOWN.equalsIgnoreCase(ipAddress)) {
            ipAddress = request.getRemoteAddr();
            if (LOCALHOST_IPV4.equals(ipAddress) || LOCALHOST_IPV6.equals(ipAddress)) {
                try {
                    InetAddress inetAddress = InetAddress.getLocalHost();
                    ipAddress = inetAddress.getHostAddress();
                } catch (UnknownHostException e) {
                    log.error(e.getMessage());
                }
            }
        }

        if (!StringUtils.isEmpty(ipAddress) && ipAddress.length() > 15 && ipAddress.contains(",")) {
            ipAddress = ipAddress.substring(0, ipAddress.indexOf(","));
        }

        return ipAddress;
    }

    public static HttpHeaders extractHeaders(HttpServletRequest request) {
        HttpHeaders headers = new HttpHeaders();

        if (request != null) {
            Enumeration<String> headerNames = request.getHeaderNames();
            while (headerNames.hasMoreElements()) {
                String headerName = headerNames.nextElement();
                String value = request.getHeader(headerName);
                headers.add(headerName, value);
            }
        }
        headers.addIfAbsent("correlationId", MDC.get("correlationId"));

        return headers;
    }

    public static InputStreamResource buildInputStreamResource(MultipartFile multipartFile) {
        InputStreamResource inputStreamResource;
        try {
            inputStreamResource = new InputStreamResource(multipartFile.getInputStream()) {
                @Override
                public long contentLength() {
                    return multipartFile.getSize();
                }

                @Override
                public String getFilename() {
                    return multipartFile.getOriginalFilename();
                }
            };
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        return inputStreamResource;
    }

    public static String generateFullName(UserInfoEntity userInfo) {
        if (userInfo == null) {
            return null;
        }
        String firstName = userInfo.getFirstName();
        String lastName = userInfo.getLastName();
        boolean fnPresent = firstName != null && !firstName.trim().isEmpty();
        boolean lnPresent = lastName != null && !lastName.trim().isEmpty();

        if (fnPresent && lnPresent) {
            return firstName.trim() + " " + lastName.trim();
        } else if (fnPresent) {
            return firstName.trim();
        } else if (lnPresent) {
            return lastName.trim();
        }
        return null;
    }

    public static long parseDuration(String duration) {
        if (duration == null || duration.trim().isEmpty()) {
            throw new IllegalArgumentException("Duration cannot be null or empty");
        }

        duration = duration.trim();

        if (duration.endsWith("ms")) {
            return Long.parseLong(duration.replace("ms", ""));
        }
        if (duration.endsWith("s")) {
            return Duration.ofSeconds(Long.parseLong(duration.replace("s", ""))).toMillis();
        }
        if (duration.endsWith("m")) {
            return Duration.ofMinutes(Long.parseLong(duration.replace("m", ""))).toMillis();
        }
        if (duration.endsWith("h")) {
            return Duration.ofHours(Long.parseLong(duration.replace("h", ""))).toMillis();
        }
        if (duration.endsWith("d")) {
            return Duration.ofDays(Long.parseLong(duration.replace("d", ""))).toMillis();
        }

        // fallback: assume milliseconds
        try {
            return Long.parseLong(duration);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Invalid duration format: " + duration);
        }
    }

    public static Long parseLocalDateTimeToLong(LocalDateTime localDateTime){
        if (localDateTime == null) {
            return null;
        }
        return localDateTime.atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli();
    }

}
