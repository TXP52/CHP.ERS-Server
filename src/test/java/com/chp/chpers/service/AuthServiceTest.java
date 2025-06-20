package com.chp.chpers.service;

import com.chp.chpers.common.constant.ErrorEnum;
import com.chp.chpers.common.constant.UserStatusEnum;
import com.chp.chpers.common.exception.APIException;
import com.chp.chpers.config.security.user.CustomUserDetailsService;
import com.chp.chpers.constant.ClaimConstant;
import com.chp.chpers.dto.AuthDTO;
import com.chp.chpers.entity.UserEntity;
import com.chp.chpers.entity.UserInfoEntity;
import com.chp.chpers.repository.UserInfoRepository;
import com.chp.chpers.repository.UserRepository;
import com.chp.chpers.service.impl.AuthServiceImpl;
import com.google.api.client.googleapis.auth.oauth2.GoogleIdToken;
import java.lang.reflect.Method;

import com.google.api.client.googleapis.auth.oauth2.GoogleIdTokenVerifier;
import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import static org.mockito.Mockito.*;
import org.mockito.Mock;

import org.mockito.Mockito;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import org.mockito.quality.Strictness;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @InjectMocks
    @Spy
    private AuthServiceImpl authService;

    @Mock private JwtService jwtService;
    @Mock private UserRepository userRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private AuthenticationProvider authProvider;
    @Mock private UserInfoRepository userInfoRepository;
    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(authService, "jwtExpiration", "3600000");
        ReflectionTestUtils.setField(authService, "googleClientId",
                "***REMOVED***");
    }


    // =======================================   login  =======================================
    // Đăng nhập thành công
    @Test
    void login_success() {
        String username = "testuser";
        String password = "password";
        AuthDTO.LoginRequest request = new AuthDTO.LoginRequest(username, password);

        UserEntity user = new UserEntity();
        user.setUsername(username);
        user.setIsDeleted(false);

        UserInfoEntity userInfo = new UserInfoEntity();
        user.setUserInfo(userInfo);

        Authentication auth = new UsernamePasswordAuthenticationToken(username, password);

        when(authProvider.authenticate(any())).thenReturn(auth);
        when(userRepository.findByUsernameWithUserInfo(username)).thenReturn(Optional.of(user));
        when(jwtService.generateAccessToken(anyMap(), any())).thenReturn("accessToken");
        when(jwtService.generateRefreshToken(anyMap(), any())).thenReturn("refreshToken");

        AuthDTO.LoginResponse response = authService.login(request);

        assertNotNull(response);
        assertEquals("accessToken", response.accessToken());
        assertEquals("refreshToken", response.refreshToken());
        assertEquals(username, response.username());

        verify(userRepository).findByUsernameWithUserInfo(username);
        verify(authProvider).authenticate(any());
    }

    //Sai mật khẩu
    @Test
    void login_wrongPassword_throwsBadCredentialsException() {
        String username = "testuser";
        String password = "wrongpassword";
        AuthDTO.LoginRequest request = new AuthDTO.LoginRequest(username, password);

        when(authProvider.authenticate(any()))
                .thenThrow(new BadCredentialsException("Invalid password"));

        BadCredentialsException ex = assertThrows(BadCredentialsException.class, () -> {
            authService.login(request);
        });

        assertEquals("Invalid password", ex.getMessage());
        verify(authProvider).authenticate(any());
        verifyNoInteractions(userRepository);
    }

    //User không tồn tại
    @Test
    void login_userNotFound_throwsAPIException() {
        String username = "nonexistentuser";
        String password = "password";
        AuthDTO.LoginRequest request = new AuthDTO.LoginRequest(username, password);

        Authentication auth = new UsernamePasswordAuthenticationToken(username, password);
        when(authProvider.authenticate(any())).thenReturn(auth);
        when(userRepository.findByUsernameWithUserInfo(username)).thenReturn(Optional.empty());

        APIException ex = assertThrows(APIException.class, () -> {
            authService.login(request);
        });

        assertEquals(ErrorEnum.NOT_FOUND.getCode(), ex.getErrorCode());
        assertTrue(ex.getMessage().contains("Không tìm thấy tài nguyên"));
        verify(authProvider).authenticate(any());
        verify(userRepository).findByUsernameWithUserInfo(username);
    }

    //User bị xóa
    @Test
    void login_userIsDeleted_throwsAPIException() {
        String username = "lockeduser";
        String password = "password";
        AuthDTO.LoginRequest request = new AuthDTO.LoginRequest(username, password);

        UserEntity user = new UserEntity();
        user.setUsername(username);
        user.setIsDeleted(true);

        UserInfoEntity userInfo = new UserInfoEntity();
        user.setUserInfo(userInfo);

        when(authProvider.authenticate(any()))
                .thenThrow(new APIException(ErrorEnum.ACCESS_DENIED, "Bạn không có quyền truy cập tài nguyên này"));
        APIException ex = assertThrows(APIException.class, () -> {
            authService.login(request);
        });

        assertEquals(ErrorEnum.ACCESS_DENIED.getCode(), ex.getErrorCode());
        assertTrue(ex.getMessage().contains("Bạn không có quyền truy cập tài nguyên này"));
        verify(authProvider).authenticate(any());
    }

    // =======================================  adminResetPassword  =======================================
    @Test
    void adminResetPassword_success() {
        String email = "user@example.com";
        String newPassword = "newPassword123";
        String encodedPassword = "encodedPassword123";

        AuthDTO.AdminResetPasswordRequest request =
                new AuthDTO.AdminResetPasswordRequest(email, newPassword);

        UserEntity user = new UserEntity();
        user.setEmail(email);
        user.setPassword("oldPassword");
        user.setRefreshToken("someOldToken");

        when(userRepository.findByEmail(email)).thenReturn(Optional.of(user));
        when(passwordEncoder.encode(newPassword)).thenReturn(encodedPassword);
        when(userRepository.save(any(UserEntity.class))).thenAnswer(inv -> inv.getArgument(0));

        authService.adminResetPassword(request);

        assertEquals(encodedPassword, user.getPassword());
        assertNull(user.getRefreshToken());
        assertNotNull(user.getUpdatedAt());

        verify(userRepository).findByEmail(email);
        verify(passwordEncoder).encode(newPassword);
        verify(userRepository).save(user);
    }

    @Test
    void adminResetPassword_userNotFound_throwsException() {
        String email = "notfound@example.com";
        String newPassword = "newPassword123";

        AuthDTO.AdminResetPasswordRequest request =
                new AuthDTO.AdminResetPasswordRequest(email, newPassword);

        when(userRepository.findByEmail(email)).thenReturn(Optional.empty());

        APIException exception = assertThrows(APIException.class,
                () -> authService.adminResetPassword(request));

        assertEquals("Không tìm thấy tài nguyên", exception.getMessage());
        verify(userRepository).findByEmail(email);
    }
    // =======================================  logout  =======================================
    @Test
    void logout_nullToken_shouldReturnEarly() {
        AuthDTO.LogoutRequest request = new AuthDTO.LogoutRequest(null);
        authService.logout(request);
        verifyNoInteractions(jwtService);
    }

    @Test
    void logout_emptyToken_shouldReturnEarly() {
        AuthDTO.LogoutRequest request = new AuthDTO.LogoutRequest("");
        authService.logout(request);
        verifyNoInteractions(jwtService);
    }

    @Test
    void logout_tokenNotRefresh_shouldReturnEarly() {
        String token = "validToken";
        Claims claims = mock(Claims.class);
        when(jwtService.extractAllClaims(token)).thenReturn(claims);
        when(claims.get("tokenType", String.class)).thenReturn("ACCESS_TOKEN");

        AuthDTO.LogoutRequest request = new AuthDTO.LogoutRequest(token);
        authService.logout(request);

        verify(jwtService).extractAllClaims(token);
        verify(claims).get("token_type", String.class);
        verify(claims, never()).get("auth_user_id", Integer.class);
    }

    @Test
    void logout_invalidToken_shouldCatchJwtException() {
        String token = "invalidToken";
        when(jwtService.extractAllClaims(token)).thenThrow(new JwtException("Invalid"));

        AuthDTO.LogoutRequest request = new AuthDTO.LogoutRequest(token);
        authService.logout(request);

        verify(jwtService).extractAllClaims(token);
    }
    @Test
    void logout_validRefreshToken_shouldInvalidate() {
        String token = "refreshToken";
        Claims claims = mock(Claims.class);

        when(jwtService.extractAllClaims(token)).thenReturn(claims);
        when(claims.get(ClaimConstant.TOKEN_TYPE, String.class)).thenReturn(ClaimConstant.REFRESH_TOKEN);
        when(claims.get(ClaimConstant.AUTH_USER_ID, Integer.class)).thenReturn(123);

        UserEntity user = new UserEntity();
        user.setId(123);
        user.setRefreshToken(token);

        when(userRepository.findById(123)).thenReturn(Optional.of(user));
        when(userRepository.save(any())).thenReturn(user);

        AuthDTO.LogoutRequest request = new AuthDTO.LogoutRequest(token);
        authService.logout(request);

        verify(userRepository).findById(123);
        verify(userRepository).save(user);
        assertNull(user.getRefreshToken());
    }

    // =======================================  refresh  =======================================
    @Test
    void refresh_nullToken_throwsException() {
        AuthDTO.RefreshTokenRequest request = new AuthDTO.RefreshTokenRequest(null);
        APIException ex = assertThrows(APIException.class, () -> authService.refresh(request));
        assertEquals(ErrorEnum.UNAUTHORIZED.getCode(), ex.getErrorCode());
    }

    @Test
    void refresh_emptyToken_throwsException() {
        AuthDTO.RefreshTokenRequest request = new AuthDTO.RefreshTokenRequest("");
        APIException ex = assertThrows(APIException.class, () -> authService.refresh(request));
        assertEquals(ErrorEnum.UNAUTHORIZED.getCode(), ex.getErrorCode());
    }

    @Test
    void refresh_invalidToken_throwsException() {
        String token = "bad";
        AuthDTO.RefreshTokenRequest request = new AuthDTO.RefreshTokenRequest(token);
        when(jwtService.extractAllClaims(token)).thenThrow(new io.jsonwebtoken.JwtException("bad token"));        APIException ex = assertThrows(APIException.class, () -> authService.refresh(request));
        assertEquals(ErrorEnum.UNAUTHORIZED.getCode(), ex.getErrorCode());
    }

    @Test
    void refresh_tokenNotRefreshType_throwsException() {
        String token = "notRefresh";
        Claims claims = mock(Claims.class);
        when(jwtService.extractAllClaims(token)).thenReturn(claims);
        when(claims.get(ClaimConstant.TOKEN_TYPE, String.class)).thenReturn("ACCESS_TOKEN");
        AuthDTO.RefreshTokenRequest request = new AuthDTO.RefreshTokenRequest(token);
        APIException ex = assertThrows(APIException.class, () -> authService.refresh(request));
        assertEquals(ErrorEnum.INVALID_INPUT_COMMON.getCode(), ex.getErrorCode());
    }

    @Test
    void refresh_userIdNull_throwsException() {
        String token = "refresh";
        Claims claims = mock(Claims.class);
        when(jwtService.extractAllClaims(token)).thenReturn(claims);
        when(claims.get(ClaimConstant.TOKEN_TYPE, String.class)).thenReturn(ClaimConstant.REFRESH_TOKEN);
        when(claims.get(ClaimConstant.AUTH_USER_ID, Integer.class)).thenReturn(null);
        AuthDTO.RefreshTokenRequest request = new AuthDTO.RefreshTokenRequest(token);
        APIException ex = assertThrows(APIException.class, () -> authService.refresh(request));
        assertEquals(ErrorEnum.UNAUTHORIZED.getCode(), ex.getErrorCode());
    }

    @Test
    void refresh_userNotFound_throwsException() {
        String token = "refresh";
        Claims claims = mock(Claims.class);
        when(jwtService.extractAllClaims(token)).thenReturn(claims);
        when(claims.get(ClaimConstant.TOKEN_TYPE, String.class)).thenReturn(ClaimConstant.REFRESH_TOKEN);
        when(claims.get(ClaimConstant.AUTH_USER_ID, Integer.class)).thenReturn(123);
        when(userRepository.findByIdWithUserInfo(123)).thenReturn(Optional.empty());
        AuthDTO.RefreshTokenRequest request = new AuthDTO.RefreshTokenRequest(token);
        APIException ex = assertThrows(APIException.class, () -> authService.refresh(request));
        assertEquals(ErrorEnum.NOT_FOUND.getCode(), ex.getErrorCode());
    }

    @Test
    void refresh_tokenMismatch_throwsException() {
        String token = "refresh";
        Claims claims = mock(Claims.class);
        when(jwtService.extractAllClaims(token)).thenReturn(claims);
        when(claims.get(ClaimConstant.TOKEN_TYPE, String.class)).thenReturn(ClaimConstant.REFRESH_TOKEN);
        when(claims.get(ClaimConstant.AUTH_USER_ID, Integer.class)).thenReturn(123);
        UserEntity user = new UserEntity();
        user.setRefreshToken("otherToken");
        when(userRepository.findByIdWithUserInfo(123)).thenReturn(Optional.of(user));
        AuthDTO.RefreshTokenRequest request = new AuthDTO.RefreshTokenRequest(token);
        APIException ex = assertThrows(APIException.class, () -> authService.refresh(request));
        assertEquals(ErrorEnum.UNAUTHORIZED.getCode(), ex.getErrorCode());
    }

    @Test
    void refresh_validToken_success() {
        String token = "refresh";
        Claims claims = mock(Claims.class);
        when(jwtService.extractAllClaims(token)).thenReturn(claims);
        when(claims.get(ClaimConstant.TOKEN_TYPE, String.class)).thenReturn(ClaimConstant.REFRESH_TOKEN);
        when(claims.get(ClaimConstant.AUTH_USER_ID, Integer.class)).thenReturn(123);
        UserEntity user = new UserEntity();
        user.setId(123);
        user.setUsername("user");
        user.setEmail("mail");
        user.setRefreshToken(token);
        user.setAvatarUrl("avatar");
        UserInfoEntity info = new UserInfoEntity();
        info.setFirstName("A");
        info.setLastName("B");
        user.setUserInfo(info);
        when(userRepository.findByIdWithUserInfo(123)).thenReturn(Optional.of(user));
        when(jwtService.generateAccessToken(anyMap(), any())).thenReturn("access");
        when(jwtService.generateRefreshToken(anyMap(), any())).thenReturn("refresh");
        AuthDTO.RefreshTokenRequest request = new AuthDTO.RefreshTokenRequest(token);
        AuthDTO.LoginResponse resp = authService.refresh(request);
        assertNotNull(resp);
        assertEquals("access", resp.accessToken());
        assertEquals("refresh", resp.refreshToken());
        assertEquals("user", resp.username());
        assertEquals("A B", resp.fullName());
        assertEquals("avatar", resp.avatarUrl());
        assertEquals("mail", resp.email());
        assertEquals(123, resp.id());
    }
}