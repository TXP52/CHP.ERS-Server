package com.chp.chpers.dto.auth;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;


public record RefreshTokenRequest(
        @NotBlank String refreshToken
) {
}
