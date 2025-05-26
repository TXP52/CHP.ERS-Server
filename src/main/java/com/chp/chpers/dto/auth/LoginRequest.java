package com.chp.chpers.dto.auth;

import jakarta.validation.constraints.NotBlank;
import org.checkerframework.common.value.qual.MinLen;

public record LoginRequest(
        @NotBlank String username,
        @NotBlank String password
) {}
