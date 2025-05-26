package com.chp.chpers.dto.auth;



import jakarta.validation.constraints.NotBlank;

import java.util.List;


public record LoginResponse(
        @NotBlank String accessToken,
        @NotBlank String refreshToken,
        @NotBlank long expireIn,
        List<String> roles
) { }

