package com.chp.chpers.dto.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class AuthDTO {
    public static record LoginRequest(
            @NotBlank String username, // Giữ nguyên là username hoặc email tùy theo logic xác thực
            @NotBlank String password
    ) {}

    public record GoogleLoginRequest(
            @NotBlank(message = "Google ID token không được để trống")
            String token
    ) {}


    // LoginResponse đã bao gồm các trường id, email, avatarUrl từ lần trước
    public static record LoginResponse(
            @NotBlank String accessToken,
            @NotBlank String refreshToken,
            long expireIn, // Thời gian hết hạn của accessToken
            Integer id,
            String email,
            String username,
            String fullName,
            String avatarUrl
    ) { }

    public static record RefreshTokenRequest(
            @NotBlank String refreshToken
    ) {
    }

    // DTO cho request logout, chứa refresh token
    public static record LogoutRequest(
            @NotBlank String refreshToken
    ) {
    }

    public static record AdminResetPasswordRequest(
            @NotBlank @Email(message = "Email không hợp lệ")
            String email,

            @NotBlank(message = "Mật khẩu mới không được để trống")
            @Size(min = 6, message = "Mật khẩu mới phải có ít nhất 6 ký tự") // Thêm validation cho độ dài mật khẩu
            String newPassword
    ) {}

}