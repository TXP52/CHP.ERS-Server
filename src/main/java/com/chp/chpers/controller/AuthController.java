package com.chp.chpers.controller;

import com.chp.chpers.common.dto.APIResponse;
import com.chp.chpers.dto.auth.*;
import com.chp.chpers.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;

@RestController
@RequiredArgsConstructor
@RequestMapping("auth")
public class AuthController {

    private final AuthService authService;

    @PostMapping("login")
    public ResponseEntity<APIResponse<AuthDTO.LoginResponse>> login(
            @Valid @RequestBody AuthDTO.LoginRequest req, HttpServletResponse httpServletResponse) {
        // AuthService sẽ xử lý việc đặt cookie
        AuthDTO.LoginResponse loginResponse = authService.login(req, httpServletResponse);
        return APIResponse.build(loginResponse);
    }

    @PostMapping("refresh")
    public ResponseEntity<APIResponse<AuthDTO.LoginResponse>> refresh(
            HttpServletRequest request, HttpServletResponse httpServletResponse) {
        // AuthService sẽ đọc refresh token từ cookie và đặt cookie mới
        AuthDTO.LoginResponse refreshResponse = authService.refresh(request, httpServletResponse);
        return APIResponse.build(refreshResponse);
    }

    @PostMapping("logout")
    public ResponseEntity<APIResponse<String>> logout(
            HttpServletRequest request, HttpServletResponse httpServletResponse) {
        // AuthService sẽ đọc refresh token từ cookie (nếu có) và xóa các cookie
        authService.logout(request, httpServletResponse);
        return APIResponse.build("Đăng xuất thành công");
    }

    @GetMapping("google")
    public void googleLogin(HttpServletResponse res) throws IOException {
        // Logic này không thay đổi, vì nó là redirect sang Google OAuth2
        res.sendRedirect("/oauth2/authorization/google");
    }
}