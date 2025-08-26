package com.chp.chpers.service.impl;

import com.chp.chpers.common.event.user.NewUserRegisteredEvent;
import com.google.api.client.googleapis.auth.oauth2.GoogleAuthorizationCodeTokenRequest;
import com.google.api.client.googleapis.auth.oauth2.GoogleTokenResponse;
import com.chp.chpers.common.constant.ErrorEnum;
import com.chp.chpers.common.constant.UserStatusEnum;
import com.chp.chpers.common.exception.APIException;
import com.chp.chpers.common.util.CommonUtil;
import com.chp.chpers.config.cache.UserContextCacheService;
import com.chp.chpers.constant.ClaimConstant;
import com.chp.chpers.dto.AuthDTO;
import com.chp.chpers.entity.UserEntity;
import com.chp.chpers.entity.UserInfoEntity;
import com.chp.chpers.repository.UserRepository;
import com.chp.chpers.repository.UserInfoRepository;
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
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.security.GeneralSecurityException;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.Map;

@RequiredArgsConstructor
@Service
@Slf4j
public class AuthServiceImpl implements AuthService {

    private final JwtService jwtService;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationProvider authProvider;
    private final UserInfoRepository userInfoRepository;
    private final UserContextCacheService userContextCacheService;


    @Value("${google.client.id}")
    private String googleClientId;

    @Value("${google.client.secret}")
    private String googleClientSecret;

    @Value("${jwt.expiration}")
    private String jwtExpiration;

    private final ApplicationEventPublisher eventPublisher;


    @Override
    @Transactional
    public AuthDTO.LoginResponse googleLogin(AuthDTO.GoogleLoginRequest request) {
        try {
            // 1. Đổi authorization_code và xác thực ID Token
            GoogleIdToken.Payload payload = exchangeCodeAndVerifyToken(request.code(), request.redirectUri());

            String email = payload.getEmail();
            String googleId = payload.getSubject();
            String avatar = (String) payload.get("picture");
            String name = (String) payload.get("name");

            if (email == null || !payload.getEmailVerified()) {
                throw new APIException(ErrorEnum.INVALID_INPUT_COMMON, "Email Google chưa được xác thực");
            }

            // 2. Tìm hoặc tạo user
            UserEntity user = userRepository.findByEmailAndGoogleIdWithUserInfo(email, googleId)
                    .orElseGet(() -> createGoogleUser(email, googleId, avatar, name));

            // 4. Cập nhật thông tin Google nếu cần
            updateGoogleUserInfo(user, googleId, avatar);

            // 3. Validate user status (same as normal login)
            validateUserStatus(user);

            // 5. Tạo mock Authentication cho consistency với normal login
            Authentication googleAuth = createGoogleAuthentication(user);

            // 6. Generate JWT tokens using SAME logic as normal login
            userContextCacheService.reloadUserContext(user.getId());
            return generateTokenResponse(user, googleAuth);

        } catch (GeneralSecurityException | IOException e) {
            log.error("Error exchanging/verifying Google token: {}", e.getMessage(), e);
            throw new APIException(ErrorEnum.INVALID_INPUT_COMMON, "Mã xác thực không hợp lệ hoặc đã hết hạn.");
        }
    }

    private GoogleIdToken.Payload exchangeCodeAndVerifyToken(String code, String redirectUri) throws GeneralSecurityException, IOException {
        GoogleTokenResponse tokenResponse = new GoogleAuthorizationCodeTokenRequest(
                new NetHttpTransport(),
                new GsonFactory(),
                googleClientId,
                googleClientSecret,
                code,
                redirectUri)
                .execute();

        GoogleIdTokenVerifier verifier = new GoogleIdTokenVerifier.Builder(new NetHttpTransport(), new GsonFactory())
                // **Audience check**: Đảm bảo token này được cấp cho ứng dụng này
                .setAudience(Collections.singletonList(googleClientId))
                // **Issuer check**: Đảm bảo token này được cấp bởi Google
                .setIssuers(Arrays.asList("https://accounts.google.com", "accounts.google.com"))
                .build();

        // Sử dụng verifier để xác thực ID token lấy từ response
        GoogleIdToken idToken = verifier.verify(tokenResponse.getIdToken());

        if (idToken == null) {
            throw new GeneralSecurityException("ID Token không hợp lệ. Xác thực thất bại.");
        }

        return idToken.getPayload();
    }

    @Override
    public AuthDTO.LoginResponse login(AuthDTO.LoginRequest request) {
        Authentication auth = authProvider.authenticate(
                new UsernamePasswordAuthenticationToken(
                        request.username(), request.password()));

        UserEntity user = userRepository.findByUsernameWithUserInfo(request.username())
                .orElseThrow(() ->
                        new APIException(ErrorEnum.NOT_FOUND, "User not found with username: " + request.username()));
        userContextCacheService.reloadUserContext(user.getId());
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
        UserEntity user = userRepository.findByIdWithUserInfo(userId)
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

        UserEntity user = userRepository.findByEmail(request.email())
                .orElseThrow(() -> new APIException(ErrorEnum.NOT_FOUND,
                        "Không tìm thấy người dùng với email: " + request.email()));

        String encodedPassword = passwordEncoder.encode(request.newPassword());
        user.setPassword(encodedPassword);
        user.setUpdatedAt(LocalDateTime.now());
        user.setRefreshToken(null); // Invalidate current refresh token

        userRepository.save(user);
        log.info("Password reset successfully for user: {}", request.email());
    }

    // ============= PRIVATE HELPER METHODS =============

    private UserEntity createGoogleUser(String email, String googleId, String avatar, String name) {
        // 1. Khởi tạo UserEntity mới
        UserEntity user = new UserEntity();
        user.setEmail(email);
        user.setGoogleId(googleId);
        user.setAvatarUrl(avatar);
        user.setStatus(UserStatusEnum.ACTIVE);
        user.setCreatedAt(LocalDateTime.now());
        user.setIsDeleted(false);

        // 2. Tạo username từ phần trước ký tự '@' trong email, đảm bảo duy nhất
        String baseUsername = email.split("@")[0];
        String usernameCandidate = baseUsername;
        int counter = 1;
        while (userRepository.existsByUsername(usernameCandidate)) {
            usernameCandidate = baseUsername + counter++;
        }
        user.setUsername(usernameCandidate);

        // 3. Lưu user vào database trước (để có ID sinh ra)
        UserEntity savedUser = userRepository.save(user);

        // 4. Tạo một UserInfoEntity rỗng, gán mối quan hệ OneToOne với user vừa lưu
        UserInfoEntity userInfo = new UserInfoEntity();
        userInfo.setUser(savedUser);

        // Mặc định các trường còn lại (firstName, lastName, address,...) đều để null
        // Bạn có thể gán isDeleted, version, history, ... tùy chính sách
        userInfo.setIsDeleted(false);


        // 5. Lưu UserInfoEntity vào database
        UserInfoEntity savedUserInfo = userInfoRepository.save(userInfo);

        // 6. Gán lại về cho đối tượng user (nếu cần giữ quan hệ hai chiều)
        savedUser.setUserInfo(savedUserInfo);

        eventPublisher.publishEvent(new NewUserRegisteredEvent(this, savedUser.getId(), savedUser.getUsername()));
        log.info("Published NewUserRegisteredEvent for new user ID: {}", savedUser.getId());

        // 7. Trả về UserEntity đã bao gồm cả userInfo
        return savedUser;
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
            userRepository.save(user);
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
        userRepository.save(user);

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
        UserEntity user = userRepository.findById(userId).orElse(null);
        if (user != null && refreshTokenString.equals(user.getRefreshToken())) {
            user.setRefreshToken(null);
            user.setUpdatedAt(LocalDateTime.now());
            userRepository.save(user);
            log.info("Successfully invalidated refresh token for user ID: {}", userId);
        } else if (user != null) {
            log.warn("Refresh token mismatch for user ID: {}", userId);
        } else {
            log.warn("User not found for ID {} during logout.", userId);
        }
    }
}