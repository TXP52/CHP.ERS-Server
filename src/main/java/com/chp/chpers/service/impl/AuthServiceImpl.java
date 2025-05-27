package com.chp.chpers.service.impl;

import com.chp.chpers.constant.ClaimConstant;
import com.chp.chpers.common.constant.ErrorEnum;
import com.chp.chpers.dto.auth.*;
import com.chp.chpers.common.exception.APIException;
import com.chp.chpers.entity.RoleEntity;
import com.chp.chpers.entity.UserEntity;
import com.chp.chpers.repository.UserEntityRepository;
import com.chp.chpers.service.AuthService;
import com.chp.chpers.service.JwtService;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RequiredArgsConstructor
@Service
@Slf4j
public class AuthServiceImpl implements AuthService {

    private final JwtService jwtService;
    private final UserEntityRepository userEntityRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationProvider authProvider;

    @Value("${jwt.expiration}")
    private long accessTokenValidityMs;

    @Value("${jwt.refresh.expiration}")
    private long refreshTokenValidityMs;

    private final String ACCESS_TOKEN_COOKIE_NAME = "accessToken";
    private final String REFRESH_TOKEN_COOKIE_NAME = "refreshToken";

    @Override
    public AuthDTO.LoginResponse login(AuthDTO.LoginRequest request, HttpServletResponse httpServletResponse) {
        // 1) Xác thực bằng provider
        Authentication auth = authProvider.authenticate(
                new UsernamePasswordAuthenticationToken(
                        request.username(), request.password()));

        UserEntity user = userEntityRepository.findByEmail(request.username())
                .orElseThrow(() ->
                        new APIException(ErrorEnum.NOT_FOUND,"User"));

        // 2) Lấy role
        List<String> roles = user.getRoles().stream()
                .map(RoleEntity::getName)
                .toList();

        // 3) Claims chung
        Map<String,Object> claims = Map.of(
                ClaimConstant.AUTH_USER_ID,    user.getId(),
                ClaimConstant.AUTH_USER_NAME,  user.getEmail(),
                ClaimConstant.AUTH_USER_ROLES, roles
        );

        // 4) Generate JWT
        String accessToken  = jwtService.generateToken(claims, auth);
        String refreshToken = jwtService.generateRefreshToken(claims, auth);

        // 5) Lưu refresh vào DB
        user.setRefreshToken(refreshToken);
        user.setUpdatedAt(LocalDateTime.now());
        userEntityRepository.save(user);

        // 6) Thiết lập cookies
        addTokenCookie(httpServletResponse, ACCESS_TOKEN_COOKIE_NAME, accessToken, accessTokenValidityMs);
        addTokenCookie(httpServletResponse, REFRESH_TOKEN_COOKIE_NAME, refreshToken, refreshTokenValidityMs);

        return new AuthDTO.LoginResponse(
                accessToken, // Vẫn trả về để client có thể biết (tùy chọn sử dụng)
                refreshToken, // Vẫn trả về để client có thể biết (tùy chọn sử dụng)
                System.currentTimeMillis() + accessTokenValidityMs);
    }

    @Override
    public AuthDTO.LoginResponse refresh(HttpServletRequest httpServletRequest, HttpServletResponse httpServletResponse) {
        // 1) Lấy refresh token từ cookie
        String refreshTokenFromCookie = getTokenFromCookie(httpServletRequest, REFRESH_TOKEN_COOKIE_NAME);
        if (refreshTokenFromCookie == null || refreshTokenFromCookie.isEmpty()) {
            throw new APIException(ErrorEnum.UNAUTHORIZED, "Refresh token không được tìm thấy trong cookie.");
        }

        // 2) Trích xuất thông tin từ token
        final Claims claims;
        try {
            claims = jwtService.extractClaim(refreshTokenFromCookie, c -> c);
        } catch (JwtException e) {
            throw new APIException(ErrorEnum.UNAUTHORIZED, "Refresh token không hợp lệ hoặc đã hết hạn.");
        }


        // 3) Kiểm tra loại token
        final String tokenType = claims.get(ClaimConstant.TOKEN_TYPE, String.class);
        if (!ClaimConstant.REFRESH_TOKEN.equals(tokenType)) {
            throw new APIException(ErrorEnum.INVALID_INPUT_COMMON, "Token không phải là refresh token.");
        }

        // 4) Lấy thông tin từ token
        final Long userId = claims.get(ClaimConstant.AUTH_USER_ID, Long.class);
        final String name = claims.get(ClaimConstant.AUTH_USER_NAME, String.class);
        final Object roleObject = claims.get(ClaimConstant.AUTH_USER_ROLES, Object.class);
        List<String> roles = new ArrayList<>();
        if (roleObject instanceof List<?>) {
            roles = ((List<?>) roleObject).stream()
                    .map(String::valueOf)
                    .toList();
        }

        // 5) Kiểm tra token có khớp với token trong database không
        UserEntity user = userEntityRepository.findById(userId.intValue())
                .orElseThrow(() -> new APIException(ErrorEnum.NOT_FOUND, "Không tìm thấy thông tin người dùng"));

        if (user.getRefreshToken() == null || !user.getRefreshToken().equals(refreshTokenFromCookie)) {
            // Nếu token không khớp, có thể token đã bị thu hồi hoặc là token cũ. Xóa cookie phía client.
            deleteTokenCookie(httpServletResponse, ACCESS_TOKEN_COOKIE_NAME);
            deleteTokenCookie(httpServletResponse, REFRESH_TOKEN_COOKIE_NAME);
            throw new APIException(ErrorEnum.UNAUTHORIZED, "Refresh token không hợp lệ hoặc đã hết hạn.");
        }

        // 6) Tạo token mới
        Map<String, Object> newClaims = buildClaimsFromAuthentication(name, userId, roles);
        String newAccessToken = jwtService.generateToken(newClaims, null);
        String newRefreshToken = jwtService.generateRefreshToken(newClaims, null);

        // 7) Cập nhật refresh token trong database
        user.setRefreshToken(newRefreshToken);
        user.setUpdatedAt(LocalDateTime.now());
        userEntityRepository.save(user);

        // 8) Cập nhật cookies
        addTokenCookie(httpServletResponse, ACCESS_TOKEN_COOKIE_NAME, newAccessToken, accessTokenValidityMs);
        addTokenCookie(httpServletResponse, REFRESH_TOKEN_COOKIE_NAME, newRefreshToken, refreshTokenValidityMs);

        return new AuthDTO.LoginResponse(
                newAccessToken,
                newRefreshToken,
                System.currentTimeMillis() + accessTokenValidityMs);
    }

    @Override
    public void logout(HttpServletRequest httpServletRequest, HttpServletResponse httpServletResponse) {
        String refreshTokenFromCookie = getTokenFromCookie(httpServletRequest, REFRESH_TOKEN_COOKIE_NAME);

        if (refreshTokenFromCookie == null || refreshTokenFromCookie.isEmpty()) {
            // Không có refresh token trong cookie, có thể đã logout rồi hoặc chưa login
            // Xóa cookie access token (nếu có) để đảm bảo sạch sẽ
            deleteTokenCookie(httpServletResponse, ACCESS_TOKEN_COOKIE_NAME);
            log.info("Không tìm thấy refresh token trong cookie khi logout.");
            // Không cần throw lỗi, chỉ cần đảm bảo client không còn token
            return;
        }

        try {
            final Claims claims = jwtService.extractClaim(refreshTokenFromCookie, c -> c);
            final String tokenType = claims.get(ClaimConstant.TOKEN_TYPE, String.class);

            if (!ClaimConstant.REFRESH_TOKEN.equals(tokenType)) {
                log.warn("Token trong cookie không phải là refresh token khi logout.");
                // Dù không phải refresh token, vẫn nên xóa cookie
            } else {
                final Long userId = claims.get(ClaimConstant.AUTH_USER_ID, Long.class);
                if (userId != null) {
                    UserEntity user = userEntityRepository.findById(userId.intValue()).orElse(null);
                    if (user != null && refreshTokenFromCookie.equals(user.getRefreshToken())) {
                        user.setRefreshToken(null); // Xóa refresh token khỏi DB
                        user.setUpdatedAt(LocalDateTime.now());
                        userEntityRepository.save(user);
                        log.info("Đăng xuất thành công và đã xóa refresh token khỏi DB cho user ID: {}", userId);
                    } else if (user != null) {
                        log.warn("Refresh token từ cookie không khớp với DB cho user ID: {}. Có thể token đã được refresh hoặc bị thu hồi.", userId);
                        // Vẫn xóa token hiện tại trong DB của user nếu có để tăng cường bảo mật
                        if (user.getRefreshToken() != null) {
                            user.setRefreshToken(null);
                            user.setUpdatedAt(LocalDateTime.now());
                            userEntityRepository.save(user);
                        }
                    }
                } else {
                    log.warn("Không thể lấy User ID từ refresh token khi logout.");
                }
            }
        } catch (JwtException e) {
            log.warn("Refresh token trong cookie không hợp lệ khi logout: {}", e.getMessage());
            // Token không hợp lệ, không cần làm gì với DB, chỉ xóa cookie
        } catch (Exception e) {
            log.error("Lỗi không xác định khi xử lý logout từ refresh token cookie: {}", e.getMessage(), e);
            // Lỗi không mong muốn, vẫn cố gắng xóa cookie
        } finally {
            // Luôn xóa cookies phía client khi logout
            deleteTokenCookie(httpServletResponse, ACCESS_TOKEN_COOKIE_NAME);
            deleteTokenCookie(httpServletResponse, REFRESH_TOKEN_COOKIE_NAME);
        }
    }

    private Map<String, Object> buildClaimsFromAuthentication(String username, Long userId, List<String> roles) {
        final Map<String, Object> claims = new LinkedHashMap<>();
        claims.put(ClaimConstant.AUTH_USER_ID, userId);
        claims.put(ClaimConstant.AUTH_USER_NAME, username);
        claims.put(ClaimConstant.AUTH_USER_ROLES, roles);
        // Không đặt TOKEN_TYPE ở đây nữa, vì JwtService sẽ tự xử lý cho access và refresh
        return claims;
    }

    private void addTokenCookie(HttpServletResponse response, String cookieName, String token, long maxAgeMs) {
        Cookie cookie = new Cookie(cookieName, token);
        cookie.setHttpOnly(true);
        cookie.setPath("/"); // Cookie có thể truy cập từ mọi path
        cookie.setMaxAge((int) (maxAgeMs / 1000)); // Chuyển từ ms sang giây
        // cookie.setSecure(true); // Bỏ comment dòng này khi triển khai trên HTTPS
        response.addCookie(cookie);
    }

    private void deleteTokenCookie(HttpServletResponse response, String cookieName) {
        Cookie cookie = new Cookie(cookieName, null);
        cookie.setHttpOnly(true);
        cookie.setPath("/");
        cookie.setMaxAge(0); // Xóa cookie
        // cookie.setSecure(true); // Bỏ comment dòng này khi triển khai trên HTTPS
        response.addCookie(cookie);
    }

    private String getTokenFromCookie(HttpServletRequest request, String cookieName) {
        if (request.getCookies() != null) {
            for (Cookie cookie : request.getCookies()) {
                if (cookieName.equals(cookie.getName())) {
                    return cookie.getValue();
                }
            }
        }
        return null;
    }
}