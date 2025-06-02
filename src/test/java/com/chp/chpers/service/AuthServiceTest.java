package com.chp.chpers.service;

import com.chp.chpers.common.constant.ErrorEnum;
import com.chp.chpers.common.exception.APIException;
import com.chp.chpers.dto.AuthDTO;
import com.chp.chpers.entity.UserEntity;
import com.chp.chpers.entity.UserInfoEntity;
import com.chp.chpers.repository.UserRepository;
import com.chp.chpers.service.impl.AuthServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private JwtService jwtService;

    @Mock
    private UserRepository userRepository;

    @Mock
    private AuthenticationProvider authProvider;

    @InjectMocks
    private AuthServiceImpl authService;
    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(authService, "jwtExpiration", "3600000");
    }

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

        Authentication auth = new UsernamePasswordAuthenticationToken(username, password);
        when(authProvider.authenticate(any())).thenReturn(auth);
        when(userRepository.findByUsernameWithUserInfo(username)).thenReturn(Optional.of(user));
        when(jwtService.generateAccessToken(anyMap(), any())).thenReturn("accessToken");
        when(jwtService.generateRefreshToken(anyMap(), any())).thenReturn("refreshToken");

        APIException ex = assertThrows(APIException.class, () -> {
            authService.login(request);
        });

        assertEquals(ErrorEnum.INVALID_CREDENTIALS.getCode(), ex.getErrorCode());
        assertTrue(ex.getMessage().contains("Sai tên đăng nhập hoặc mật khẩu"));
        verify(authProvider).authenticate(any());
        verify(userRepository).findByUsernameWithUserInfo(username);
    }
}
