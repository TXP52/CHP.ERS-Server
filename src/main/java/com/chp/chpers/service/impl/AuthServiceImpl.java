package com.chp.chpers.service.impl;

import com.chp.chpers.common.constant.ErrorEnum;
import com.chp.chpers.common.constant.UserStatusEnum;
import com.chp.chpers.common.exception.APIException;
import com.chp.chpers.common.util.CommonUtil;
import com.chp.chpers.constant.ClaimConstant;
import com.chp.chpers.dto.auth.AuthDTO;
import com.chp.chpers.entity.RoleEntity;
import com.chp.chpers.entity.UserEntity;
import com.chp.chpers.entity.UserInfoEntity;
import com.chp.chpers.repository.UserEntityRepository;
import com.chp.chpers.service.AuthService;
import com.chp.chpers.service.JwtService;
import com.chp.chpers.util.TokenClaimsBuilder;
import com.google.api.client.googleapis.auth.oauth2.GoogleIdToken;
import com.google.api.client.googleapis.auth.oauth2.GoogleIdTokenVerifier;
import com.google.api.client.http.javanet.NetHttpTransport;
import com.google.api.client.json.gson.GsonFactory;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.security.GeneralSecurityException;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.Map;

@RequiredArgsConstructor
@Service
@Slf4j
public class AuthServiceImpl implements AuthService {

    private final JwtService jwtService;
    private final UserEntityRepository userEntityRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationProvider authProvider;
    
    @Value("${google.client.id}")
    private String googleClientId;
    
    @Value("${jwt.expiration}")
    private String jwtExpiration;

    @Override
    @Transactional
    public AuthDTO.LoginResponse googleLogin(AuthDTO.GoogleLoginRequest request) {
        try {
            // 1. Verify Google ID token
            GoogleIdToken.Payload payload = verifyGoogleIdToken(request.token());

            String email = payload.getEmail();
            String googleId = payload.getSubject();
            String avatar = (String) payload.get("picture");
            String name = (String) payload.get("name");

            if (email == null || !payload.getEmailVerified()) {
                throw new APIException(ErrorEnum.INVALID_INPUT_COMMON, "Email Google chưa được xác thực");
            }

            // 2. Tìm hoặc tạo user
            UserEntity user = userEntityRepository.findByEmailWithUserInfo(email)
                    .orElseGet(() -> createGoogleUser(email, googleId, avatar, name));

            // 3. Validate user status (same as normal login)
            validateUserStatus(user);

            // 4. Cập nhật thông tin Google nếu cần
            updateGoogleUserInfo(user, googleId, avatar);

            // 5. Tạo mock Authentication cho consistency với normal login
            Authentication googleAuth = createGoogleAuthentication(user);

            // 6. Generate JWT tokens using SAME logic as normal login
            return generateTokenResponse(user, googleAuth);

        } catch (GeneralSecurityException | IOException e) {
            log.error("Error verifying Google ID token", e);
            throw new APIException(ErrorEnum.INVALID_INPUT_COMMON, "Token Google không hợp lệ");
        }
    }

    @Override
    public AuthDTO.LoginResponse login(AuthDTO.LoginRequest request) {
        // Authenticate user
        Authentication auth = authProvider.authenticate(
                new UsernamePasswordAuthenticationToken(
                        request.username(), request.password()));

        // Get user with UserInfo
        UserEntity user = userEntityRepository.findByUsernameWithUserInfo(request.username())
                .orElseThrow(() ->
                        new APIException(ErrorEnum.NOT_FOUND, "User not found with username: " + request.username()));

        return generateTokenResponse(user, auth);
    }

    @Override
    public AuthDTO.LoginResponse refresh(AuthDTO.RefreshTokenRequest request) {
        String refreshTokenString = request.refreshToken();
        if (refreshTokenString == null || refreshTokenString.isEmpty()) {
            throw new APIException(ErrorEnum.UNAUTHORIZED, "Refresh token is missing.");
        }

        // Validate refresh token
        final Claims claims;
        try {
            claims = jwtService.extractAllClaims(refreshTokenString);
        } catch (JwtException e) {
            throw new APIException(ErrorEnum.UNAUTHORIZED, "Refresh token is invalid or expired.");
        }

        // Validate token type
        final String tokenType = claims.get(ClaimConstant.TOKEN_TYPE, String.class);
        if (!ClaimConstant.REFRESH_TOKEN.equals(tokenType)) {
            throw new APIException(ErrorEnum.INVALID_INPUT_COMMON, "Token is not a refresh token.");
        }

        final Integer userId = claims.get(ClaimConstant.AUTH_USER_ID, Integer.class);
        if (userId == null) {
            throw new APIException(ErrorEnum.UNAUTHORIZED, "User ID not found in refresh token.");
        }

        // Get user and validate refresh token
        UserEntity user = userEntityRepository.findByIdWithUserInfo(userId)
                .orElseThrow(() -> new APIException(ErrorEnum.NOT_FOUND, "User not found for refresh token."));

        if (user.getRefreshToken() == null || !user.getRefreshToken().equals(refreshTokenString)) {
            throw new APIException(ErrorEnum.UNAUTHORIZED, "Refresh token mismatch or has been revoked.");
        }

        // Create new authentication for token generation
        Authentication refreshedAuth = new UsernamePasswordAuthenticationToken(
                user.getUsername(), null, null);

        return generateTokenResponse(user, refreshedAuth);
    }

    @Override
    public void logout(AuthDTO.LogoutRequest request) {
        String refreshTokenString = request.refreshToken();
        if (refreshTokenString == null || refreshTokenString.isEmpty()) {
            log.info("Refresh token is missing in logout request.");
            return;
        }

        try {
            final Claims claims = jwtService.extractAllClaims(refreshTokenString);
            final String tokenType = claims.get(ClaimConstant.TOKEN_TYPE, String.class);

            if (!ClaimConstant.REFRESH_TOKEN.equals(tokenType)) {
                log.warn("Token in logout request is not a refresh token.");
                return;
            }

            final Integer userId = claims.get(ClaimConstant.AUTH_USER_ID, Integer.class);
            if (userId != null) {
                invalidateUserRefreshToken(userId, refreshTokenString);
            }
        } catch (JwtException e) {
            log.warn("Invalid refresh token during logout: {}", e.getMessage());
        } catch (Exception e) {
            log.error("Unexpected error during logout: {}", e.getMessage(), e);
        }
    }

    @Override
    @Transactional
    public void adminResetPassword(AuthDTO.AdminResetPasswordRequest request) {
        log.info("Admin reset password request for email: {}", request.email());

        UserEntity user = userEntityRepository.findByEmail(request.email())
                .orElseThrow(() -> new APIException(ErrorEnum.NOT_FOUND, 
                        "Không tìm thấy người dùng với email: " + request.email()));

        String encodedPassword = passwordEncoder.encode(request.newPassword());
        user.setPassword(encodedPassword);
        user.setUpdatedAt(LocalDateTime.now());
        user.setRefreshToken(null); // Invalidate current refresh token

        userEntityRepository.save(user);
        log.info("Password reset successfully for user: {}", request.email());
    }

    // ============= PRIVATE HELPER METHODS =============

    private GoogleIdToken.Payload verifyGoogleIdToken(String idToken)
            throws GeneralSecurityException, IOException {

        GoogleIdTokenVerifier verifier = new GoogleIdTokenVerifier.Builder(
                new NetHttpTransport(),
                new GsonFactory())
                .setAudience(Collections.singletonList(googleClientId))
                .build();

        GoogleIdToken token = verifier.verify(idToken);
        if (token == null) {
            throw new APIException(ErrorEnum.INVALID_INPUT_COMMON, "Token Google không hợp lệ");
        }

        return token.getPayload();
    }

    private UserEntity createGoogleUser(String email, String googleId, String avatar, String name) {
        UserEntity user = new UserEntity();
        user.setEmail(email);
        user.setGoogleId(googleId);
        user.setAvatarUrl(avatar);
        user.setStatus(UserStatusEnum.INACTIVE); // Google users active ngay
        user.setCreatedAt(LocalDateTime.now());
        user.setIsDeleted(false);

        // Tạo username từ email
        String username = email.split("@")[0];
        // Đảm bảo username unique
        int counter = 1;
        String originalUsername = username;
        while (userEntityRepository.existsByUsername(username)) {
            username = originalUsername + counter++;
        }
        user.setUsername(username);

        return userEntityRepository.save(user);
    }

    private void updateGoogleUserInfo(UserEntity user, String googleId, String avatar) {
        boolean needUpdate = false;

        if (user.getGoogleId() == null || !user.getGoogleId().equals(googleId)) {
            user.setGoogleId(googleId);
            needUpdate = true;
        }

        if (avatar != null && !avatar.equals(user.getAvatarUrl())) {
            user.setAvatarUrl(avatar);
            needUpdate = true;
        }

        if (needUpdate) {
            user.setUpdatedAt(LocalDateTime.now());
            userEntityRepository.save(user);
        }
    }

    /**
     * ✅ CENTRALIZED validation - same for both login methods
     */
    private void validateUserStatus(UserEntity user) {
        if (Boolean.TRUE.equals(user.getIsDeleted())) {
            throw new APIException(ErrorEnum.INVALID_INPUT_COMMON, "Tài khoản bị khóa");
        }
        if (UserStatusEnum.INACTIVE.equals(user.getStatus())) {
            throw new APIException(ErrorEnum.INVALID_INPUT_COMMON, "Tài khoản chưa được kích hoạt");
        }
    }

    /**
     * ✅ Create mock Authentication for Google login to maintain consistency
     */
    private Authentication createGoogleAuthentication(UserEntity user) {
        return new UsernamePasswordAuthenticationToken(
                user.getUsername(), 
                null, // No password for Google auth
                user.getRoles().stream()
                        .map(role -> new org.springframework.security.core.authority.SimpleGrantedAuthority(role.getName()))
                        .toList()
        );
    }

    /**
     * ✅ UNIFIED token generation - SAME logic for both login methods
     */
    private AuthDTO.LoginResponse generateTokenResponse(UserEntity user, Authentication auth) {
        UserInfoEntity userInfo = user.getUserInfo();
        String fullName = CommonUtil.generateFullName(userInfo);
        String username = user.getUsername();

        // ✅ Use TokenClaimsBuilder for BOTH methods - ensures consistency
        Map<String, Object> accessClaims = TokenClaimsBuilder.builder().buildAccessToken(user);
        String accessToken = jwtService.generateAccessToken(accessClaims, auth);

        Map<String, Object> refreshClaims = TokenClaimsBuilder.builder().buildRefreshToken(user);
        String refreshToken = jwtService.generateRefreshToken(refreshClaims, auth);

        // Save refresh token
        user.setRefreshToken(refreshToken);
        user.setUpdatedAt(LocalDateTime.now());
        userEntityRepository.save(user);

        long expirationMs = CommonUtil.parseDuration(jwtExpiration);

        return new AuthDTO.LoginResponse(
                accessToken,
                refreshToken,
                System.currentTimeMillis() + expirationMs,
                user.getId(),
                user.getEmail(),
                username,
                fullName,
                user.getAvatarUrl()
        );
    }

    /**
     * Invalidate refresh token của user
     */
    private void invalidateUserRefreshToken(Integer userId, String refreshTokenString) {
        UserEntity user = userEntityRepository.findById(userId).orElse(null);
        if (user != null && refreshTokenString.equals(user.getRefreshToken())) {
            user.setRefreshToken(null);
            user.setUpdatedAt(LocalDateTime.now());
            userEntityRepository.save(user);
            log.info("Successfully invalidated refresh token for user ID: {}", userId);
        } else if (user != null) {
            log.warn("Refresh token mismatch for user ID: {}", userId);
        } else {
            log.warn("User not found for ID {} during logout.", userId);
        }
    }
}