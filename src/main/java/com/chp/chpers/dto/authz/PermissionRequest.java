package com.chp.chpers.dto.authz;


import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;


public record PermissionRequest(
        @NotBlank String name,
        @Size(max = 255) String description,
        @Size(max = 100) String groupName
) {}

