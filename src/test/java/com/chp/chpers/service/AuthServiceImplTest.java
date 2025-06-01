package com.chp.chpers.service;

import com.chp.chpers.common.constant.ErrorEnum;
import com.chp.chpers.common.exception.APIException;
import com.chp.chpers.dto.AuthDTO;
import com.chp.chpers.entity.UserEntity;
import com.chp.chpers.entity.UserInfoEntity;
import com.chp.chpers.repository.UserEntityRepository;
import com.chp.chpers.repository.UserInfoEntityRepository;
import com.chp.chpers.service.impl.AuthServiceImpl;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class AuthServiceImplTest {
    @InjectMocks
    private AuthServiceImpl authService;
    @Mock
    private JwtService jwtService;
    @Mock private UserEntityRepository userEntityRepository;
    @Mock private UserInfoEntityRepository userInfoEntityRepository;
    @Mock private AuthenticationProvider authenticationProvider;
    @Mock private PasswordEncoder passwordEncoder;
    private UserEntity user;
    private UserInfoEntity userInfo;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(authService, "jwtExpiration", "3600000");

        userInfo = new UserInfoEntity();
        userInfo.setIsDeleted(false);

        user = new UserEntity();
        user.setId(1);
        user.setUsername("testuser");
        user.setPassword("encodedPass");
        user.setEmail("test@example.com");
        user.setIsDeleted(false);
        user.setUserInfo(userInfo);
    }

    //Request đăng nhập hợp lệ
    @Test
    void login_shouldReturnToken_whenValidCredentials() {
        AuthDTO.LoginRequest request = new AuthDTO.LoginRequest("testuser", "password");
        Authentication auth = mock(Authentication.class);

        when(authenticationProvider.authenticate(any())).thenReturn(auth);
        when(userEntityRepository.findByUsernameWithUserInfo("testuser"))
                .thenReturn(Optional.of(user));
        when(jwtService.generateAccessToken((Map<String, Object>) any(), any())).thenReturn("access-token");
        when(jwtService.generateRefreshToken((Map<String, Object>) any(), any())).thenReturn("refresh-token");

        AuthDTO.LoginResponse response = authService.login(request);

        assertNotNull(response);
        assertEquals("access-token", response.accessToken());
        assertEquals("refresh-token", response.refreshToken());
        assertEquals("test@example.com", response.email());
        // Đảm bảo user được lưu
        verify(userEntityRepository).save(any());
    }

    // Trường hợp username không tồn tại trong DB
    @Test
    void login_shouldThrow_whenUserNotFound() {
        AuthDTO.LoginRequest request = new AuthDTO.LoginRequest("notfound", "password");
        Authentication auth = mock(Authentication.class);

        // Cho phép authenticate thành công nhưng user không tồn tại
        when(authenticationProvider.authenticate(any())).thenReturn(auth);
        when(userEntityRepository.findByUsernameWithUserInfo("notfound"))
                .thenReturn(Optional.empty());

        APIException ex = assertThrows(APIException.class, () -> authService.login(request));
        assertEquals(ErrorEnum.NOT_FOUND.getCode(), ex.getErrorCode());
        assertEquals(ErrorEnum.NOT_FOUND.getHttpStatus(), ex.getHttpStatus());
    }


    //Request refresh token hợp lệ
    @Test
    void refresh_shouldReturnNewTokens_whenValid() {
        AuthDTO.RefreshTokenRequest request = new AuthDTO.RefreshTokenRequest("valid-token");
        // Payload JWT hợp lệ
        Claims claims = mock(Claims.class);
        when(jwtService.extractAllClaims("valid-token")).thenReturn(claims);
        when(claims.get("token_type", String.class)).thenReturn("refresh_token");
        when(claims.get("u_id", Integer.class)).thenReturn(1);

        user.setRefreshToken("valid-token");
        when(userEntityRepository.findByIdWithUserInfo(1)).thenReturn(Optional.of(user));
        // Tạo lại token mới
        when(jwtService.generateAccessToken(any(Map.class), any(Authentication.class))).thenReturn("access-token");
        when(jwtService.generateRefreshToken(any(Map.class), any(Authentication.class))).thenReturn("refresh-token");
        AuthDTO.LoginResponse response = authService.refresh(request);

        assertEquals("access-token", response.accessToken());
        assertEquals("refresh-token", response.refreshToken());
    }

    //Request với token lỗi
    @Test
    void refresh_shouldThrow_whenInvalidToken() {
        AuthDTO.RefreshTokenRequest request = new AuthDTO.RefreshTokenRequest("bad-token");
        when(jwtService.extractAllClaims("bad-token")).thenThrow(new JwtException("invalid"));

        APIException ex = assertThrows(APIException.class, () -> authService.refresh(request));
        assertEquals(ErrorEnum.UNAUTHORIZED.getCode(), ex.getErrorCode());
        assertEquals(ErrorEnum.UNAUTHORIZED.getHttpStatus(), ex.getHttpStatus());
    }

    //Admin reset password hợp lệ
    @Test
    void adminResetPassword_shouldUpdatePassword() {
        AuthDTO.AdminResetPasswordRequest request =
                new AuthDTO.AdminResetPasswordRequest("test@example.com", "newpass");

        when(userEntityRepository.findByEmail("test@example.com"))
                .thenReturn(Optional.of(user));
        when(passwordEncoder.encode("newpass")).thenReturn("hashed");

        authService.adminResetPassword(request);
        // Kiểm tra user được lưu với mật khẩu mới và refresh token null
        verify(userEntityRepository).save(argThat(u ->
                u.getPassword().equals("hashed") &&
                        u.getRefreshToken() == null
        ));
    }

    //Trường hợp admin reset cho email không tồn tại
    @Test
    void adminResetPassword_shouldThrow_whenUserNotFound() {
        AuthDTO.AdminResetPasswordRequest request =
                new AuthDTO.AdminResetPasswordRequest("notfound@example.com", "newpass");

        when(userEntityRepository.findByEmail("notfound@example.com")).thenReturn(Optional.empty());

        assertThrows(APIException.class, () -> authService.adminResetPassword(request));
    }
}
