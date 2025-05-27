package com.chp.chpers.service.impl;

import com.chp.chpers.common.constant.ErrorEnum;
import com.chp.chpers.common.exception.APIException;
import com.chp.chpers.common.util.CommonUtil;
import com.chp.chpers.constant.ClaimConstant;
import com.chp.chpers.dto.auth.AuthDTO;
import com.chp.chpers.entity.RoleEntity;
import com.chp.chpers.entity.UserEntity;
import com.chp.chpers.entity.UserInfoEntity; // Thêm import
import com.chp.chpers.repository.UserEntityRepository;
import com.chp.chpers.service.AuthService;
import com.chp.chpers.service.JwtService;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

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



    @Override
    public AuthDTO.LoginResponse login(AuthDTO.LoginRequest request) {
        Authentication auth = authProvider.authenticate(
                new UsernamePasswordAuthenticationToken(
                        request.username(), request.password()));

        // Sử dụng phương thức mới để lấy cả UserInfoEntity
        UserEntity user = userEntityRepository.findByUsernameWithUserInfo(request.username())
                .orElseThrow(() ->
                        new APIException(ErrorEnum.NOT_FOUND, "User not found with email: " + request.username()));

        UserInfoEntity userInfo = user.getUserInfo(); // Sẽ không có query mới nếu JOIN FETCH thành công
        String fullName = CommonUtil.generateFullName(userInfo);
        String username = user.getEmail(); // Giả sử username chính là email dùng để đăng nhập

        List<String> roles = user.getRoles().stream()
                .map(RoleEntity::getName)
                .toList();

        Map<String, Object> baseClaims = new LinkedHashMap<>();
        baseClaims.put(ClaimConstant.AUTH_USER_ID, user.getId());
        baseClaims.put(ClaimConstant.AUTH_USER_NAME, username); // Sử dụng username (email)
        baseClaims.put(ClaimConstant.AUTH_USER_ROLES, roles);
        // Cân nhắc thêm fullName vào claims nếu cần thiết ở phía client khi giải mã token
        // baseClaims.put("fullName", fullName);

        Map<String, Object> accessClaims = new LinkedHashMap<>(baseClaims);
        accessClaims.put(ClaimConstant.TOKEN_TYPE, ClaimConstant.ACCESS_TOKEN);
        String accessToken = jwtService.generateToken(accessClaims, auth);

        Map<String, Object> refreshClaims = new LinkedHashMap<>(baseClaims);
        refreshClaims.put(ClaimConstant.TOKEN_TYPE, ClaimConstant.REFRESH_TOKEN);
        String refreshToken = jwtService.generateRefreshToken(refreshClaims, auth);

        user.setRefreshToken(refreshToken);
        user.setUpdatedAt(LocalDateTime.now());
        userEntityRepository.save(user);

        return new AuthDTO.LoginResponse(
                accessToken,
                refreshToken,
                System.currentTimeMillis() + accessTokenValidityMs,
                user.getId(),
                user.getEmail(),
                username, // username (trong trường hợp này là email)
                fullName, // fullName từ UserInfoEntity
                user.getAvatarUrl()
        );
    }

    @Override
    public AuthDTO.LoginResponse refresh(AuthDTO.RefreshTokenRequest request) {
        String refreshTokenString = request.refreshToken();
        if (refreshTokenString == null || refreshTokenString.isEmpty()) {
            throw new APIException(ErrorEnum.UNAUTHORIZED, "Refresh token is missing.");
        }

        final Claims claims;
        try {
            claims = jwtService.extractClaim(refreshTokenString, c -> c);
        } catch (JwtException e) {
            throw new APIException(ErrorEnum.UNAUTHORIZED, "Refresh token is invalid or expired.");
        }

        final String tokenType = claims.get(ClaimConstant.TOKEN_TYPE, String.class);
        if (!ClaimConstant.REFRESH_TOKEN.equals(tokenType)) {
            throw new APIException(ErrorEnum.INVALID_INPUT_COMMON, "Token is not a refresh token.");
        }

        final Integer userIdInt = claims.get(ClaimConstant.AUTH_USER_ID, Integer.class);
        if (userIdInt == null) {
            throw new APIException(ErrorEnum.UNAUTHORIZED, "User ID not found in refresh token.");
        }

        // Sử dụng phương thức mới để lấy UserEntity cùng UserInfoEntity
        UserEntity user = userEntityRepository.findByIdWithUserInfo(userIdInt)
                .orElseThrow(() -> new APIException(ErrorEnum.NOT_FOUND, "User not found for refresh token."));

        if (user.getRefreshToken() == null || !user.getRefreshToken().equals(refreshTokenString)) {
            throw new APIException(ErrorEnum.UNAUTHORIZED, "Refresh token mismatch or has been revoked.");
        }

        UserInfoEntity userInfo = user.getUserInfo();
        String fullName = CommonUtil.generateFullName(userInfo);
        String currentUsername = user.getEmail();


        @SuppressWarnings("unchecked") // rolesObject từ claims
        List<String> roles = (List<String>) claims.get(ClaimConstant.AUTH_USER_ROLES, List.class);
        if (roles == null) roles = new ArrayList<>();


        List<GrantedAuthority> authorities = roles.stream()
                .map(SimpleGrantedAuthority::new)
                .collect(Collectors.toList());
        Authentication refreshedAuth = new UsernamePasswordAuthenticationToken(currentUsername, null, authorities);

        Map<String, Object> baseNewClaims = new LinkedHashMap<>();
        baseNewClaims.put(ClaimConstant.AUTH_USER_ID, user.getId());
        baseNewClaims.put(ClaimConstant.AUTH_USER_NAME, currentUsername);
        baseNewClaims.put(ClaimConstant.AUTH_USER_ROLES, roles);
        // baseNewClaims.put("fullName", fullName); // Tương tự, cân nhắc thêm vào claims

        Map<String, Object> newAccessClaims = new LinkedHashMap<>(baseNewClaims);
        newAccessClaims.put(ClaimConstant.TOKEN_TYPE, ClaimConstant.ACCESS_TOKEN);
        String newAccessToken = jwtService.generateToken(newAccessClaims, refreshedAuth);

        Map<String, Object> newRefreshClaims = new LinkedHashMap<>(baseNewClaims);
        newRefreshClaims.put(ClaimConstant.TOKEN_TYPE, ClaimConstant.REFRESH_TOKEN);
        String newRefreshToken = jwtService.generateRefreshToken(newRefreshClaims, refreshedAuth);

        user.setRefreshToken(newRefreshToken);
        user.setUpdatedAt(LocalDateTime.now());
        userEntityRepository.save(user);

        return new AuthDTO.LoginResponse(
                newAccessToken,
                newRefreshToken,
                System.currentTimeMillis() + accessTokenValidityMs,
                user.getId(),
                user.getEmail(),
                currentUsername, // username (trong trường hợp này là email)
                fullName,        // fullName
                user.getAvatarUrl()
        );
    }

    @Override
    public void logout(AuthDTO.LogoutRequest request) {
        String refreshTokenString = request.refreshToken();
        if (refreshTokenString == null || refreshTokenString.isEmpty()) {
            log.info("Refresh token is missing in logout request.");
            return;
        }
        try {
            final Claims claims = jwtService.extractClaim(refreshTokenString, c -> c);
            final String tokenType = claims.get(ClaimConstant.TOKEN_TYPE, String.class);

            if (!ClaimConstant.REFRESH_TOKEN.equals(tokenType)) {
                log.warn("Token in logout request is not a refresh token.");
                return;
            }
            final Integer userIdInt = claims.get(ClaimConstant.AUTH_USER_ID, Integer.class);
            if (userIdInt != null) {
                UserEntity user = userEntityRepository.findById(userIdInt).orElse(null); // Không cần UserInfo khi logout
                if (user != null && refreshTokenString.equals(user.getRefreshToken())) {
                    user.setRefreshToken(null);
                    user.setUpdatedAt(LocalDateTime.now());
                    userEntityRepository.save(user);
                    log.info("Successfully logged out and invalidated refresh token for user ID: {}", userIdInt);
                } else if (user != null) {
                    log.warn("Refresh token from request did not match DB for user ID: {}. Possible token reuse or already invalidated.", userIdInt);
                } else {
                    log.warn("User not found for ID {} during logout.", userIdInt);
                }
            } else {
                log.warn("Could not extract User ID from refresh token during logout.");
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
        log.info("Yêu cầu đặt lại mật khẩu từ quản trị viên cho email: {}", request.email());

        UserEntity user = userEntityRepository.findByEmail(request.email())
                .orElseThrow(() -> new APIException(ErrorEnum.NOT_FOUND, "Không tìm thấy người dùng với email: " + request.email()));

        String encodedPassword = passwordEncoder.encode(request.newPassword());
        user.setPassword(encodedPassword);
        user.setUpdatedAt(LocalDateTime.now());
        // Vô hiệu hóa refresh token hiện tại của người dùng để tăng bảo mật
        user.setRefreshToken(null);

        userEntityRepository.save(user);

        log.info("Đã đặt lại mật khẩu thành công cho người dùng với email: {}", request.email());
    }

}
