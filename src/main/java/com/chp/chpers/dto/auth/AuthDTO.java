package com.chp.chpers.dto.auth;

import jakarta.validation.constraints.NotBlank;

public class AuthDTO {
    public static record LoginRequest(
            @NotBlank String username,
            @NotBlank String password
    ) {}

    public static record LoginResponse(
            @NotBlank String accessToken,
            @NotBlank String refreshToken,
            @NotBlank long expireIn
    ) { }

    public static record RefreshTokenRequest(
            @NotBlank String refreshToken
    ) {
    }
}
