package com.chp.chpers.controller;

import com.chp.chpers.common.dto.APIResponse;
import com.chp.chpers.dto.AuthDTO;
import com.chp.chpers.service.AuthService;
import com.chp.chpers.service.EmailService;
import com.chp.chpers.service.EmailTemplateService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@Tag(name = "Authentication", description = "API Xác thực và Đăng nhập")
@RequestMapping("auth")
public class AuthController {

    private final AuthService authService;
    private final EmailService emailService;
    private final EmailTemplateService emailTemplateService;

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

    @GetMapping("/test-email")
    @Operation(summary = "Gửi email kiểm tra (chỉ dùng cho dev)")
    public ResponseEntity<APIResponse<String>> testEmail(@RequestParam String to) {
        // Dữ liệu cho email
        String title = "Đây là email kiểm tra từ hệ thống CHP-ERS";
        String message = "Email này được gửi vào lúc <b>" + java.time.LocalDateTime.now() + "</b>.<br/>Nếu bạn nhận được email này, chức năng gửi mail đã hoạt động thành công.";
        String ctaLink = "https://chp-ers.io.vn";
        String ctaText = "Về trang chủ";

        // 1. Tạo nội dung HTML từ template
        String htmlContent = emailTemplateService.generateNotificationHtml(title, message, ctaLink, ctaText);

        // 2. Gửi email (hàm này là async)
        emailService.sendEmail(to, title, htmlContent);

        return APIResponse.build("Yêu cầu gửi email đã được thực hiện. Vui lòng kiểm tra hộp thư của: " + to);
    }


}