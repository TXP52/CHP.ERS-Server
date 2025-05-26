package com.chp.chpers.dto.authz;

// RoleReq.java

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RoleRequest(
        @NotBlank String name,
        @Size(max = 255) String description
) {}

