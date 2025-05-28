package com.chp.chpers.controller;

import com.chp.chpers.common.dto.APIResponse;
import com.chp.chpers.dto.auth.*;
import com.chp.chpers.service.AuthService;
import jakarta.servlet.http.HttpServletResponse; // Chỉ còn dùng cho googleLogin
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;

@RestController
@RequiredArgsConstructor
@RequestMapping("auth")
public class AuthController {

    private final AuthService authService;

    @PostMapping("login")
    public ResponseEntity<APIResponse<AuthDTO.LoginResponse>> login(
            @Valid @RequestBody AuthDTO.LoginRequest req) {
        AuthDTO.LoginResponse loginResponse = authService.login(req);
        return APIResponse.build(loginResponse);
    }

    @PostMapping("refresh")
    public ResponseEntity<APIResponse<AuthDTO.LoginResponse>> refresh(
            @Valid @RequestBody AuthDTO.RefreshTokenRequest req) { // Nhận RefreshTokenRequest từ body
        AuthDTO.LoginResponse refreshResponse = authService.refresh(req);
        return APIResponse.build(refreshResponse);
    }

    @PostMapping("logout")
    public ResponseEntity<APIResponse<String>> logout(
            @Valid @RequestBody AuthDTO.LogoutRequest req) { // Nhận LogoutRequest từ body
        authService.logout(req);
        return APIResponse.build("Đăng xuất thành công");
    }

    @PostMapping("google")
    public ResponseEntity<APIResponse<AuthDTO.LoginResponse>> googleLogin(
            @Valid @RequestBody AuthDTO.GoogleLoginRequest req) {
        AuthDTO.LoginResponse response = authService.googleLogin(req);
        return APIResponse.build(response);
    }

    @PostMapping("/reset-password")
    public ResponseEntity<APIResponse<String>> resetPassword(
            @Valid @RequestBody AuthDTO.AdminResetPasswordRequest request) {
        authService.adminResetPassword(request);
        APIResponse<String> response = new APIResponse<>();
        response.setMessage("Đặt lại mật khẩu thành công cho người dùng: " + request.email());
        response.setSuccess(true);
        return ResponseEntity.ok(response);
    }

}