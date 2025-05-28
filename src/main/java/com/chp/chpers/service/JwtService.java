package com.chp.chpers.service;

import io.jsonwebtoken.Claims;
import org.springframework.security.core.Authentication;

import java.util.Map;
import java.util.function.Function;

public interface JwtService {

    /**
     * Trích xuất toàn bộ Claims từ token.
     */
    Claims extractAllClaims(String token);

    /**
     * Trích xuất một trường claim bất kỳ theo resolver function.
     */
    <T> T extractClaim(String token, Function<Claims, T> claimsResolver);

    /**
     * Trích xuất Subject (thường là username hoặc userId dưới dạng String).
     */
    String extractSubject(String token);

    /**
     * Sinh Access Token với claims và authentication.
     */
    String generateAccessToken(Map<String, Object> extraClaims, Authentication authentication);

    /**
     * Sinh Access Token chỉ với subject và claims.
     */
    String generateAccessToken(String subject, Map<String, Object> extraClaims);

    /**
     * Sinh Refresh Token với claims và authentication.
     */
    String generateRefreshToken(Map<String, Object> extraClaims, Authentication authentication);

    /**
     * Sinh Refresh Token chỉ với subject và claims.
     */
    String generateRefreshToken(String subject, Map<String, Object> extraClaims);

    /**
     * Kiểm tra token có hợp lệ với subject cho trước không.
     */
    boolean isTokenValid(String token, String subject);

    /**
     * Kiểm tra token đã hết hạn chưa.
     */
    boolean isTokenExpired(String token);
}